# Kaagaz

Kaagaz (कागज़, "paper") is an offline maths tutor for young children. The child works sums in an ordinary notebook while a phone on a stand watches the page. When the page holds still, Kaagaz reads the working, finds the step that went wrong and asks one short question about it out loud, in Hindi, Kannada or English. It never gives the answer, and nothing the child writes or says leaves the phone.

Team Quanta's entry for the iQOO Builders Cup 2026, Smart Education track.

Status, Dec 11 2026: idea stage. This repo was created on Dec 11 and all of the code is written here from Dec 12 onward, so the commit history shows the build day by day.

## Install the preview

The preview is a smaller app than the one described below. You type the sum and the child's answer, or photograph them, and it names the mistake and speaks a hint in Hindi or English. Kannada and a second handwriting reader come later. It needs Android 8.0 or newer. It asks for the camera and no internet permission.

1. On the phone, download [kaagaz-0.5.apk](https://github.com/SyedMsidsm/Kaagaz/releases/download/v0.5/kaagaz-0.5.apk).
2. Tap the file. If Android asks, allow the app you opened it from to install unknown apps, then tap **Install**.
3. Open Kaagaz and tap **Try 53 − 17 = 46**.

With a computer and USB debugging turned on, `adb install kaagaz-0.5.apk` does the same.

To read a sum with the camera, tap **Read from the notebook**, hold the phone flat over the page and fit one sum in the frame: top number, sign and bottom number, a line, then the answer. Hold still and the photo takes itself once all three numbers are clear; otherwise tap **Take the photo**. Write with a pen and keep the digits apart. Check the numbers before tapping **Check**, because the reading can be wrong. The photo is not saved.

For the Hindi voice, the phone needs Hindi voice data downloaded once, under **Text-to-speech** in Settings. Without it the hint still shows as text.

## Why

In ASER 2024, only 33.7% of rural Class 3 children could do a two-digit subtraction with borrowing. NIPUN Bharat promised basic numeracy for every Class 3 child by 2026-27, which is this school year.

Brown and Burton showed in 1978 that children's arithmetic mistakes follow rules: a child who gets these sums wrong usually repeats one wrong method on sum after sum. A teacher with 40 notebooks has no time to work out which method each child has picked up.

## One sum, three answers

| Child writes | What happened |
|---|---|
| 53 − 17 = 36 | Correct: borrowed 10 and reduced the 5 to 4 |
| 53 − 17 = 44 | Took the smaller digit from the larger in each column |
| 53 − 17 = 46 | Borrowed 10 for the ones but never reduced the 5 |

A checker that marks right or wrong sees two wrong answers. Kaagaz sees two different methods. To the child who wrote 46 it says:

> इकाई में तुमने 10 उधार लिया, बहुत बढ़िया। अब दहाई देखो: जिससे उधार लिया, उसका क्या हुआ?
>
> "You borrowed 10 in the ones, very good. Now look at the tens: what happened to the digit you borrowed from?"

If the child is still stuck, the next hint shows a bundle of 10 sticks being opened, as in Pratham's Teaching at the Right Level, and the one after that works part of the step for the child to finish. If the child is still wrong after that, a short offline lesson on that mistake opens, followed by a new sum with the same trap.

## How it works

1. The child writes the sum in any notebook, with the phone on a stand above it.
2. The phone waits until the page holds still, then takes the picture by itself.
3. Two handwriting readers read the digits and the small borrow and carry marks. If they disagree, Kaagaz asks the child.
4. The mistake library finds the column that went wrong and the method behind it.
5. An on-device language model words one short hint, code checks every number in it, and the phone speaks it.

Two mistakes can give the same answer. On 60 − 24, smaller-from-larger and "0 − N = N" both give 44, so Kaagaz picks a next sum that tells them apart: on 52 − 17 the first gives 45, while a child whose only mistake is 0 − N = N gets 35 right.

For teachers, Kaagaz can photograph a whole class's notebooks and group the children by the mistakes they make.

## Why code finds the mistake

MalruleLib (2026) found that language models from 4B to 120B parameters got misconception reasoning right only about 40% of the time. So in Kaagaz the diagnosis is plain Kotlin that can be tested, and the language model only turns a known diagnosis into words.

Each mistake is a function that takes a sum and returns the answer that wrong method produces. Kaagaz runs all of them, plus the correct method, on the child's sum, and the ones that match the child's answer are the suspects.

| Mistake | Example | Correct | Child writes |
|---|---|---|---|
| Smaller from larger | 53 − 17 | 36 | 44 |
| Borrow without reducing | 53 − 17 | 36 | 46 |
| Borrow across zero | 403 − 127 | 276 | 376 |
| 0 − N = N | 60 − 24 | 36 | 44 |
| Forgot the carry | 47 + 38 | 85 | 75 |
| Writes the whole column sum | 47 + 38 | 85 | 715 |

Telling a child they made a mistake when they didn't is the worst thing a tutor can do, so Kaagaz stays quiet unless both readers agree and a known mistake matches.

## Stack

Everything runs on the phone. There is no server.

- Kotlin and CameraX for the app and camera
- A small digit model trained on MNIST and EMNIST, run with LiteRT
- TrOCR from Qualcomm AI Hub as the second reader
- A Gemma-class on-device language model for the wording of hints
- Sherpa-ONNX for speech in Hindi, Kannada and English

## Targets

None of these has been measured yet. The real numbers go here after testing in the prototype round, including any target we miss.

| Measure | Target |
|---|---|
| Digit reading on children's handwriting | 97% or better |
| Correct diagnosis of the mistake | 90% or better |
| False "you made a mistake" alarms | 1% or less |
| Photo to spoken hint | Under 2 seconds |
| Children tested, with a parent's consent | At least 5 by Dec 20 |
| Child data sent off the phone | None |

## Plan

- Dec 12 to 15, idea round: the mistake library with unit tests, and a preview app where the sum and the child's answer are typed, with hints spoken in Hindi or English
- Dec 16 to 20, prototype round: a camera that takes the photo when the page holds still, the digit model, so one sum works end to end from the notebook; testing with children and a demo video
- Dec 26 and 27, final in Bengaluru: the second reader, the on-device language model, the class scan, Kannada voice, and battery and heat tuning on the iQOO 16

Scope is two- and three-digit addition and subtraction, where ASER shows the gap. Multiplication and division mistakes come next.

## Repo layout

This is the planned layout, filled in as the build goes.

```
app/        Android app
mistakes/   Kotlin mistake library and its tests
training/   Colab notebooks for the digit model
docs/       deck and results
```

## Children's data

No photos of children's notebooks or handwriting samples go in this repo. Test data stays offline, with a signed parent consent form for each child.

## Sources

- ASER Centre (2025). *Annual Status of Education Report (Rural) 2024*.
- Ministry of Education. *NIPUN Bharat guidelines*.
- Brown, J. S., and Burton, R. R. (1978). Diagnostic models for procedural bugs in basic mathematical skills. *Cognitive Science*.
- Chen, Liu and Sonkar (2026). *MalruleLib*. arXiv.
- VanLehn, K. (2011). The relative effectiveness of human tutoring, intelligent tutoring systems, and other tutoring systems. *Educational Psychologist*.
- J-PAL. *Teaching at the Right Level*.
