
# QR Code Generator 

An Android application built to generate QR codes from text and URLs, save them to the gallery, and share them with other applications.

## Features

- Generate QR codes from text and URLs.
- Support for Hindi and other languages.
- Preview, save and share QR codes.
- Input validation and error handling.
- Preserve UI state across configuration changes.

## Tech Stack

Kotlin · Jetpack Compose · Material 3 · MVVM · StateFlow · Coroutines · ZXing · MediaStore · FileProvider

## Architecture

The app follows a simple MVVM architecture.

```text
MainActivity
     |
     v
QrScreen (View)
     |
     v
QrViewModel (ViewModel)
     |
     v
QrRepository (Model)
     |
     |-- ZXing       → QR Generation
     |-- MediaStore  → Save QR Image
     |-- FileProvider → Share QR Image
```

## Screenshots

<p align="center">
  <img src="screenshots/img1.jpeg" width="250"/>
  <img src="screenshots/img2.jpeg" width="250"/>
   <img src="screenshots/img3.jpeg" width="250"/> 
      <img src="screenshots/img4.jpeg" width="250"/>
</p>




