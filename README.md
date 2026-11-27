# Emotion Detection System

## Project Overview
Emotion Detection is a facial emotion recognition project that uses a Convolutional Neural Network (CNN) trained on the FER-2013 dataset. The trained model is exported to TensorFlow Lite for use in the Android application.

## Emotion Classes
- Angry
- Disgust
- Fear
- Happy
- Sad
- Surprise
- Neutral

## Technologies
- Python
- TensorFlow / Keras
- TensorFlow Lite
- Google Colab
- Kaggle FER-2013 dataset
- Android Studio

## Repository Structure
```text
Emotion-Detection/
├── README.md
├── .gitignore
├── requirements.txt
├── Backend/
│   └── emotion_detection_backend.ipynb
└── AndroidApp/
    └── (complete Android Studio project)
```

## Backend
The notebook in `Backend/` contains the workflow for:
1. Loading the FER-2013 data
2. Preparing 48 x 48 grayscale facial images
3. Building and training the CNN
4. Evaluating the model
5. Saving the Keras model as `emotion_detection.keras`
6. Converting the model to `emotion_detection.tflite`

The notebook uses a Kaggle API token (`kaggle.json`) to download dataset files. Do not upload your personal `kaggle.json` file or any API credentials to GitHub. Configure Kaggle credentials privately in your Colab runtime when running the notebook.

## Android Application
The Android application uses the TensorFlow Lite model (`emotion_detection.tflite`) and the emotion labels (`labels.txt`) stored in the app's assets directory. Keep the model filename and label order consistent with the Android source code.

## Running the Backend
Open the notebook using Google Colab. Set up Kaggle API credentials privately, then run the notebook cells in order. Training is optional if you already have the trained model files; do not overwrite a working model unless you intend to retrain it.

## Dataset
The project uses the FER-2013 facial expression dataset. Dataset access and usage are subject to the dataset provider's terms and license. The dataset itself is not included in this repository.

## Notes
- Do not commit `kaggle.json`, passwords, API tokens, or other secrets.
- Do not commit temporary files, local IDE settings, or generated build folders.
- Include the complete Android Studio source project, not only the APK.
