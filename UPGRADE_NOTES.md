# Velocity Studio scoped UI upgrade

This patch intentionally touches only:
- `MainActivity.kt`: adds a short branded launch overlay above the existing navigation.
- `ClipperViewModel.kt`: adds a creator clipping preference to analysis state and passes it into the AI request.
- `ClipperScreen.kt`: adds selectable AI clip goals and a custom instruction field.
- `AiEngineService.kt`: asks the existing AI provider to prioritize the creator's clip goal while remaining grounded in the source transcript.
- `StudioModels.kt` and `CaptionPreviewOverlay.kt`: add four caption design presets and render them in the preview.

Firebase configuration, App Check, authentication, Firestore repositories/rules, navigation destinations, existing Studio settings, and video export pipeline were not intentionally changed.

Build validation: not run in this environment because the supplied project archive does not include `gradlew` and no system Gradle executable is available. Run the existing GitHub Actions Android build before installing this patch.

## Creator assistant and processing lanes (this update)
- Added a Velocity AI creator assistant panel to both Clipper and Auto Studio. It uses the app's existing Firebase AI Logic integration and focuses on creator workflows, hooks, captions, short-form strategy, and troubleshooting.
- Added dedicated Clipper and Auto Studio processing-lane panels that surface the current operation and progress without modal popups.
- The panels currently surface the active task; a true multi-item pending queue with background scheduling and cancellation is not yet implemented. Do not treat the panels as proof that multiple videos can already be queued concurrently.
- Firebase configuration, App Check, authentication, Firestore rules, navigation, and export logic were not intentionally modified.
- Build validation remains unavailable in this environment because the project archive has no Gradle wrapper and no system Gradle executable is installed.
