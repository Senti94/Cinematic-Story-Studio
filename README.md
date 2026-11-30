# Cinematic Story Studio (Android)

A local-first Android story workspace for importing AI-written stories and arranging scene images and narration into an editable timeline.

## Current features
- Receive shared plain text from ChatGPT, Gemini and compatible apps, or import a text file.
- Import multiple images and one narration/audio file through Android's document picker.
- Keep story text, title, selected URI references and manual timing adjustments saved on the device.
- Detect scene/chapter/shot headings and screenplay-style INT./EXT. headings; otherwise split at paragraphs.
- Estimate scene timing from text length, or distribute a narration duration across scenes.
- Adjust each scene's duration (or relative weight when narration is attached).
- Export a storyboard/edit plan as text.
- Export and import a project JSON containing the story, timeline and media URI references.

## Build / install
GitHub Actions builds a debug APK for every push to `main`.

1. Open [Actions](https://github.com/Senti94/Cinematic-Story-Studio/actions).
2. Select the latest successful **Build Cinematic Story Studio APK** run.
3. Download the `Cinematic-Story-Studio-debug-APK` artifact and extract the APK.
4. Install the debug APK on your Android device (Android 8+).

## Current limitations
- This is a storyboard/timeline organizer, **not yet an in-app MP4 renderer**.
- It does not generate images, voices or music.
- Shared URI media is referenced, not copied into a self-contained project package. A JSON project containing `content://` references is mainly useful on the same device where the original file permissions still exist; it is not a media-bundling format.
- Private ChatGPT/Gemini conversation data cannot be read automatically. Import through share, paste, or files.
- Media is matched to scenes in import order; there is not yet a per-scene drag/drop asset editor.

No paid APIs are used.
