"""Train the digit reader on pictures that look like the app's: binarised ink, thin and thick pens.

    python train_digits_pen.py 9.5    (minutes to train; the shipped model is epoch 4, digits4.tflite)

Needs the same packages and data as train_digits.py.
"""
import math
import sys
import time
from pathlib import Path

import numpy as np
import tensorflow as tf
from tensorflow.keras import layers

from train_digits import emnist, struck, scaled

OUT = Path(__file__).parent / "out" / "pen"
OUT.mkdir(parents=True, exist_ok=True)

START = time.time()
MINUTES = float(sys.argv[1])


def app_like(x, y):
    """A batch drawn the way PageCutter.picture draws a blob, from a slanted, thinner or thicker pen."""
    n = tf.shape(x)[0]
    big = tf.image.resize(x, (84, 84), method="bilinear")
    u = lambda lo, hi: tf.random.uniform((n,), lo, hi)
    angle, shear = u(-0.17, 0.17), u(-0.25, 0.25)
    sx, sy = u(0.8, 1.25), u(0.85, 1.15)
    tx, ty = u(-4.0, 4.0), u(-4.0, 4.0)
    cos, sin = tf.cos(angle), tf.sin(angle)
    # output -> input mapping about the centre (42, 42)
    a0, a1 = cos / sx, (shear * cos - sin) / sx
    b0, b1 = sin / sy, (shear * sin + cos) / sy
    a2 = 42.0 - a0 * (42.0 + tx) - a1 * (42.0 + ty)
    b2 = 42.0 - b0 * (42.0 + tx) - b1 * (42.0 + ty)
    zero = tf.zeros((n,))
    big = tf.raw_ops.ImageProjectiveTransformV3(
        images=big, transforms=tf.stack([a0, a1, a2, b0, b1, b2, zero, zero], 1),
        output_shape=(84, 84), interpolation="BILINEAR", fill_mode="CONSTANT", fill_value=0.0)
    ink = tf.cast(big > tf.random.uniform((n, 1, 1, 1), 0.25, 0.55), tf.float32)
    pool = lambda v, k: tf.nn.max_pool2d(v, k, 1, "SAME")
    thinner = -pool(-ink, 5)
    thin = -pool(-ink, 3)
    pick = tf.random.uniform((n, 1, 1, 1))
    ink = tf.where(pick < 0.2, thinner, tf.where(pick < 0.45, thin, tf.where(pick < 0.8, ink, pool(ink, 3))))
    out = tf.minimum(1.0, tf.nn.avg_pool2d(ink, 3, 3, "VALID") * 1.8)
    # keep a share of the untouched pictures so the usual handwriting is not forgotten
    keep = tf.random.uniform((n, 1, 1, 1)) < 0.25
    return tf.where(keep, x, out), y


def main():
    tf.keras.utils.set_random_seed(1)
    (mx, my), (mx_test, my_test) = tf.keras.datasets.mnist.load_data()
    ex, ey = emnist("train")
    ex_test, ey_test = emnist("test")
    rng = np.random.default_rng(1)
    images = np.concatenate([mx, ex])
    labels = np.concatenate([my, ey])
    crossed = rng.choice(len(labels), 30_000, replace=False)
    x = scaled(np.concatenate([images, struck(images[crossed], rng)]))
    y = np.concatenate([labels, labels[crossed]])
    print(f"data ready {time.time() - START:.0f}s", flush=True)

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
    net.compile("adam", "sparse_categorical_crossentropy", metrics=["accuracy"])
    data = (tf.data.Dataset.from_tensor_slices((x, y)).shuffle(len(y), reshuffle_each_iteration=True)
            .batch(256, drop_remainder=True).map(app_like, num_parallel_calls=tf.data.AUTOTUNE)
            .prefetch(tf.data.AUTOTUNE))

    def export(tag):
        net.export(str(OUT / "saved_model"), verbose=False)
        conv = tf.lite.TFLiteConverter.from_saved_model(str(OUT / "saved_model"))
        conv.optimizations = [tf.lite.Optimize.DEFAULT]
        model = conv.convert()
        (OUT / f"digits{tag}.tflite").write_bytes(model)
        return model

    epoch, last = 0, 0.0
    while True:
        elapsed = (time.time() - START) / 60
        if epoch and elapsed + last > MINUTES:
            break
        net.optimizer.learning_rate = 1e-3 if elapsed < 0.55 * MINUTES else 3e-4
        t = time.time()
        h = net.fit(data, epochs=1, verbose=0)
        epoch += 1
        export(epoch)
        last = (time.time() - t) / 60
        print(f"epoch {epoch} acc {h.history['accuracy'][0]:.4f} took {last * 60:.0f}s", flush=True)
    for name, im, lab in [("MNIST", mx_test, my_test), ("EMNIST", ex_test, ey_test)]:
        print(name, "test", net.evaluate(scaled(im), lab, batch_size=512, verbose=0)[1], flush=True)
    print("DONE", flush=True)


main()
