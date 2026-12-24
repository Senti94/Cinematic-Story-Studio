# AutoCall Calculator Android prototype

Standalone Kotlin/Jetpack Compose app in this repository.

- Calculator-like home screen
- Code 75897589 opens AutoCall settings dashboard
- Auto-answer and approved-contact preference switches
- Dark navy and electric-blue theme

This is a UI prototype, not a functioning internet-calling service. The settings switches are local demo state; WebRTC, sign-in, approved contacts, call signaling and incoming-call handling are not implemented. It does not secretly enable microphones or cameras.

## Build
Open this folder in Android Studio and build the app, or use the repository's GitHub Actions workflow to create an APK artifact.

## Build APK
The workflow builds a debug APK and uploads it as an Actions artifact. Download the artifact from the workflow run page.
