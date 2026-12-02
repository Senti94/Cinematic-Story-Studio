# StorySpark — AI Story & Video Maker

StorySpark is being developed as a local-first story-to-video product with a native Android workspace and an installable web app.

## Product direction

Help creators turn scripts into scene-based videos without requiring a paid AI API for the basic workflow. Initial users include YouTube creators, Bible/history storytellers, educators and short-form video makers.

## Web app (early MVP)

The first web experience lives in `/web` and includes:
- Paste a story and split it into scenes by paragraph.
- Edit scene text and set scene durations.
- Import images and match them to scenes in selection order.
- Import narration audio.
- Preview a 16:9 scene card.
- Record and download a WebM video in browsers that support MediaRecorder.
- Install as a Progressive Web App and cache the app shell for offline use.

The current browser exporter is an early MVP: it renders scene cards and optional narration to WebM. It is not yet a full nonlinear editor, MP4 encoder, or AI image/voice generator. Keep the browser tab open during export.

## Android app

The existing native Android project is in `CinematicStoryStudioAndroid/`. It supports:
- Receive shared plain text from ChatGPT, Gemini and compatible apps, or import a text file.
- Import multiple images and one narration/audio file through Android's document picker.
- Save story text, title, selected URI references and manual timing adjustments locally.
- Detect scene/chapter/shot headings and screenplay-style INT./EXT. headings; otherwise split at paragraphs.
- Estimate scene timing from text length, or distribute a narration duration across scenes.
- Export a storyboard/edit plan as text and import/export project JSON.

The native Android app remains a storyboard/timeline organizer; the web MVP is the first browser-based video exporter. The two experiences are not yet synced.

## Web deployment

A GitHub Actions workflow at `.github/workflows/deploy-web.yml` deploys the `web/` folder to GitHub Pages when web files change on `main`.

One-time repository setup:
1. Open **Settings → Pages** in the GitHub repository.
2. Set **Build and deployment → Source** to **GitHub Actions**.
3. Open the **Actions** tab and check the **Deploy StorySpark website** workflow.
4. Once the workflow succeeds, use the Pages URL shown in the deployment.

## Android build

GitHub Actions builds a debug APK for pushes to `main`:
1. Open [Actions](https://github.com/Senti94/Cinematic-Story-Studio/actions).
2. Select the latest successful **Build Cinematic Story Studio APK** run.
3. Download the `Cinematic-Story-Studio-debug-APK` artifact and extract the APK.
4. Install the debug APK on your Android device (Android 8+).

## Monetization plan

- Start with an ad-free MVP while validating reliability and user interest.
- Add Google AdSense to eligible public website pages after the site has useful original content and meets program policies.
- Consider AdMob in the Android app after a stable release and policy review.
- Never place ads over the editor, export controls, or generated video.
- Ads and account approvals are not guaranteed; revenue depends on eligible traffic, geography, engagement and advertiser demand.

## Cost and privacy principles

- No paid APIs are required for the current MVP.
- Story text, images and audio are processed locally in the browser; there is no project upload or cloud sync yet.
- Avoid storing private API keys in client-side code.
- AI generation, cloud accounts, project sync, MP4 export and advanced editing are future phases and may require infrastructure or third-party service costs.
