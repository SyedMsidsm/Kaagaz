"""Train the digit reader on MNIST and EMNIST Digits and export it for LiteRT.

    python train_digits.py

Needs tensorflow, and EMNIST's gzip.zip saved as data/emnist.zip
(https://biometrics.nist.gov/cs_links/EMNIST/gzip.zip). MNIST downloads itself.

Model input: 1 x 28 x 28 x 1 floats from 0 to 1, pale ink on black, digit centred.
Model output: 10 probabilities, one per digit.
"""
import gzip
import zipfile
from pathlib import Path

import numpy as np
import tensorflow as tf
from tensorflow.keras import layers

HERE = Path(__file__).parent


def emnist(split):
    """EMNIST Digits, turned upright: the files store each image transposed."""
    with zipfile.ZipFile(HERE / "data" / "emnist.zip") as z:
        def idx(name, header):
            raw = gzip.decompress(z.read(f"gzip/emnist-digits-{split}-{name}-ubyte.gz"))
            return np.frombuffer(raw, np.uint8, offset=header)

        images = idx("images-idx3", 16).reshape(-1, 28, 28).transpose(0, 2, 1)
        return images, idx("labels-idx1", 8)


def scaled(images):
    return images[..., None].astype("float32") / 255


def tflite_accuracy(model_bytes, x, y):
    net = tf.lite.Interpreter(model_content=model_bytes)
    inp = net.get_input_details()[0]["index"]
    out = net.get_output_details()[0]["index"]
    net.allocate_tensors()
    right = 0
    for image, label in zip(x, y):
        net.set_tensor(inp, image[None])
        net.invoke()
        right += int(net.get_tensor(out).argmax() == label)
    return right / len(y)


def main():
    tf.keras.utils.set_random_seed(1)
    (mx, my), (mx_test, my_test) = tf.keras.datasets.mnist.load_data()
    ex, ey = emnist("train")
    ex_test, ey_test = emnist("test")

    x = scaled(np.concatenate([mx, ex]))
    y = np.concatenate([my, ey])
    order = np.random.permutation(len(y))  # validation_split takes the tail
    x, y = x[order], y[order]

    net = tf.keras.Sequential([
        layers.Input((28, 28, 1)),
        layers.Conv2D(32, 3, activation="relu", padding="same"),
        layers.MaxPooling2D(),
        layers.Conv2D(64, 3, activation="relu", padding="same"),
        layers.MaxPooling2D(),
        layers.Conv2D(128, 3, activation="relu", padding="same"),
        layers.MaxPooling2D(),
        layers.Flatten(),
        layers.Dense(128, activation="relu"),
        layers.Dropout(0.4),
        layers.Dense(10, activation="softmax"),
    ])
    # Kept outside the exported net: a phone photo is never as straight as the training set.
    train = tf.keras.Sequential([
        layers.Input((28, 28, 1)),
        layers.RandomRotation(0.04, fill_mode="constant"),
        layers.RandomTranslation(0.1, 0.1, fill_mode="constant"),
        layers.RandomZoom(0.15, fill_mode="constant"),
        net,
    ])
    train.compile("adam", "sparse_categorical_crossentropy", metrics=["accuracy"])
    train.fit(
        x, y, batch_size=256, epochs=12, validation_split=0.05, verbose=2,
        callbacks=[tf.keras.callbacks.ReduceLROnPlateau(patience=1, factor=0.3)],
    )

    out = HERE / "out"
    net.export(str(out / "saved_model"))
    converter = tf.lite.TFLiteConverter.from_saved_model(str(out / "saved_model"))
    converter.optimizations = [tf.lite.Optimize.DEFAULT]
    model = converter.convert()
    (out / "digits.tflite").write_bytes(model)
    print(f"digits.tflite: {len(model) // 1024} KB")

    # Scored from the exported file, since that is what the phone runs.
    for name, images, labels in [("MNIST", mx_test, my_test), ("EMNIST", ex_test, ey_test)]:
        accuracy = tflite_accuracy(model, scaled(images), labels)
        print(f"{name} test accuracy: {accuracy:.4f}")
        assert accuracy > 0.99, f"{name} is below 99%"


if __name__ == "__main__":
    main()
