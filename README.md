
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

## Development Story

### What AI Generated
I used AI to generate the initial Compose UI, QR generation logic, and basic save and share functionality.

### What I Improved
While reviewing the generated code, I identified and fixed several issues:

- Added UTF-8 encoding to support Hindi and other languages.
- Fixed crashes in the QR sharing functionality.
- Moved hardcoded UI text into `strings.xml`.
- Introduced suspend functions and `Dispatchers.IO` for background operations.
- Improved UI alignment, spacing and overall usability.
- Added better exception handling and error logging.
- Improved state management using StateFlow and SavedStateHandle.

### How I Tested It

- Tested QR generation with URLs, normal text and Hindi characters.
- Checked empty and long inputs.
- Tested saving images to the gallery.
- Tested sharing with other applications.
- Checked state preservation during screen rotation.
- Scanned generated QR codes using another device.


## Future Improvements

- QR scanning using CameraX and ML Kit.
- QR generation history using Room.
- Custom QR colours and designs.

---

