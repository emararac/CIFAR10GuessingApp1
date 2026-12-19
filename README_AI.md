# CIFAR-10 Guess & Learn — AI edition (IS 413)
Usman Malik and Ethan James Mararac | Java + XML | Android Studio

## Install / update
1. Extract this ZIP. If you already have the first version in Android Studio, back up your project, then copy the new `app/src/main` over your old `app/src/main` (merge folders and replace matching files). This includes 70 images, the original Activities, updated layouts, and two new Java classes.
2. Replace `app/build.gradle` with the supplied module file. Keep the root Gradle files and wrapper from your working project if they already match AGP 8.6.1 / Gradle 8.7. This ZIP still does not include a wrapper JAR. For a fresh installation create an Empty Views Activity (Java, package com.example.cifarguess, min SDK 24), copy the root Groovy Gradle files and wrapper properties, remove competing .gradle.kts scripts, and keep the generated wrapper scripts/JAR.
3. SDK 35 and JDK 17 are recommended. Sync Gradle (requires network for LiteRT) and Run. There is no API key or internet permission.
4. Optional, strongly recommended for a neural-network demo: open the published [MLCommons float CIFAR-10 ResNet8 model](https://github.com/mlcommons/tiny/blob/master/benchmark/training/image_classification/trained_models/pretrainedResnet.tflite), click **Download raw file**, rename the downloaded file **cifar10.tflite**, and put it in **app/src/main/assets/**. Rebuild and run. Do not use digit.tflite. The model binary could not be retrieved in the authoring environment and is not in this ZIP. The raw link is https://github.com/mlcommons/tiny/raw/refs/heads/master/benchmark/training/image_classification/trained_models/pretrainedResnet.tflite .
5. If the CNN is absent, invalid, or fails at runtime, the game labels its predictions as k-NN. A CNN prediction is only shown when actual Interpreter inference succeeds. Android Studio/emulator validation is still needed.

## Gameplay
Pick difficulty (4, 6, or 10 choices), then guess one image per category in a random 10-question round. After the guess, the app shows the true dataset label, learning notes, the classifier's guess, and its three highest scoring categories. It reports if the classifier is correct. Next unlocks after the prediction finishes. The final dialog compares correct answers (not weighted points), indicates how many CNN vs k-NN predictions ran, and lets you play again. Hints, points, streaks, saved best score, missed-image review, and dark mode are retained. If an inference fails completely, the human score is unaffected and the result explicitly says AI unavailable.

## How the AI works
**Default: k-nearest neighbors (k-NN)** is a small supervised learning method. It resizes the current image and the other 69 labeled examples to 8x8 RGB, compares pixel values with squared Euclidean distance, and lets the five closest examples vote. The current image is excluded so it cannot vote for itself. A vote share (e.g. 60% means 3 of 5 neighbors) is not a calibrated probability. Ties go to the lower class index. This is a deliberately small educational demo; the slide images are not an independent test set for a full CIFAR-10 benchmark. No claims of high model accuracy. A top-three entry with zero votes is a tie among zero-vote classes.

**Optional: CNN** uses a published CIFAR-10 ResNet8 float model via LiteRT. It maps the model from assets, resizes the image to 32x32, sends raw RGB float values 0–255 in NHWC order into a ByteBuffer, and invokes Interpreter.run. The model shape must be [1,32,32,3] -> [1,10], float32 both ends; output values must form a probability distribution. The largest output determines the predicted class. The order is the official CIFAR-10 class order (automobile displayed as Car). The confidence is the model's softmax score, not a guarantee of correctness. The model and preprocessing are based on the cited upstream training code; they must be verified on your device. The image examples are crops from the instructor's slide, not untouched dataset tensors, so accuracy on these images may differ from published benchmarks.

## Course alignment and new techniques
- Course: XML, LinearLayout, Activity, explicit Intent, Spinner, ListView, ArrayAdapter, OnItemClickListener, ImageView, Toast, Bitmap, ByteBuffer, MappedByteBuffer, AssetFileDescriptor, Interpreter. See IS 413 XML slides, Intents slides, ListView Week 7, ML Classes slides pp. 2–3, CIFAR-10 slides pp. 2–5 and Android deployment slides.
- Added: nearest-neighbor algorithm, simple arrays/loops and distance comparison. Reference: https://scikit-learn.org/stable/modules/neighbors.html (nearest-neighbor classification).
- Added: LiteRT dependency `com.google.ai.edge.litert:litert:1.4.2` for familiar Interpreter API; Android documentation: https://developers.google.com/edge/litert/android .
- Added: background Thread and runOnUiThread keep the quiz responsive during inference; https://developer.android.com/guide/components/processes-and-threads .
- Added: pre-trained CNN (external resource, not a student-trained model): https://github.com/mlcommons/tiny/tree/master/benchmark/training/image_classification ; model training and raw RGB pipeline: https://github.com/mlcommons/tiny/blob/master/benchmark/training/image_classification/train.py ; softmax architecture: https://github.com/mlcommons/tiny/blob/master/benchmark/training/image_classification/keras_model.py .
- Dataset: Krizhevsky, A. (2009). Learning multiple layers of features from tiny images. https://www.cs.toronto.edu/~kriz/cifar.html . The 70 images came from the supplied CIFAR-10 lecture montage, recorded in IMAGE_SOURCES.csv.
- Learning notes describe possible visual cues, not measured neural network feature attributions.

## Changed files
New: ImageClassifier.java, NearestNeighbors.java, app/src/main/assets/ADD_MODEL_HERE.txt, README_AI.md. Updated: QuizActivity.java, activity_quiz.xml, activity_main.xml, app/build.gradle. Other Java and XML files remain from the original app.

## Demo checklist
- Run in Easy mode without CNN: make a guess, check k-NN label and five-neighbor votes; try a wrong answer and hint, then check score and review.
- Rotate before and after answering: check question, choices, score and streak remain; result may recompute. Finish the round and confirm human and AI denominators, then replay.
- Add the CNN file and rebuild: check the UI specifically says CNN prediction and confidence (not k-NN). Check Logcat tag CifarAI if fallback occurs. Try Hard mode, dark mode, and airplane mode.
- Verify device build before submitting. The project was inspected and its independent nearest-neighbor algorithm tested outside Android; no Android SDK/emulator or model binary was available for an APK or CNN inference test here.
- Follow your instructor's submission instructions; ZIP is for transferring the project, not necessarily the file format to submit.
