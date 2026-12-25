# The Other Side — v1.0.0-debug

A dual-dimension 2D puzzle-platformer for Android where Real and Shadow twins cooperate through shared physics, dimension switching, anchoring mechanics, and multi-seal barriers.

## Links
- **GitHub Repository:** https://github.com/rizkhan1226-prog/the-other-side-official
- **Direct APK Download:** https://github.com/rizkhan1226-prog/the-other-side-official/releases/latest/download/app-debug.apk
- **Releases:** https://github.com/rizkhan1226-prog/the-other-side-official/releases

## Languages & Tech Stack
- **Primary Language:** Kotlin `2.4.21`
- **Build & CI/CD:** Gradle Kotlin DSL (`.gradle.kts`), Gradle `9.3.1`, AGP `9.1.1`, Temurin Java `17`, GitHub Actions (YAML + Bash)
- **Resources & Config:** Android XML (adaptive launcher icons, resources, manifest)
- **UI Framework:** Jetpack Compose (`BOM 2026.06.01`), Material 3, Edge-to-Edge landscape layout
- **Rendering & Simulation:** Custom 2D Compose `Canvas` renderer & `withFrameNanos` game loop (`GameEngine`)
- **Architecture:** MVVM (`ViewModel`, `StateFlow`, `Kotlin Coroutines` `1.10.2`)
- **Persistence:** Room `2.7.0` with KSP `2.3.14`
- **Media & Audio:** Coil `2.7.0` + real-time procedural PCM audio synthesizer (`AudioTrack`, `22050 Hz`, 16-bit mono)
- **Testing:** JUnit 4 (`4.13.2`), Robolectric `4.16.1`
- **Android SDK:** `minSdk 24` · `compileSdk / targetSdk 37`

## Key Changes in This Build
- Implemented cooperative dual-character puzzle mechanics: plate auto-anchoring, manual twin anchor toggle, multi-switch barrier lock seals, cross-realm energy tethers, barrier progress/open banners, and one-way elevated Shadow puzzle ledges.
- Integrated custom illustrated UI plaques, terrain textures, Real/Shadow character sprites, portals, hazards, relics, chapter backdrops, and a bespoke adaptive launcher icon.
- Built a layered adaptive soundtrack (Title, Real World, Shadow World, per-chapter transposition/tempo, ducking, and lifecycle pause/resume) plus expanded SFX (footsteps, anchor chimes, seal locks, barrier rumbles, shard cascades) and a quick mute toggle.
- Added automated GitHub Actions debug APK build & GitHub Release publishing pipeline targeting `releases/latest/download/app-debug.apk`.
- Verified with **13 passing unit/Robolectric tests** covering level solvability (`LevelValidator`), Level 1 end-to-end dual-plate completion, barrier requirements, anchoring, and audio synthesis/ducking/muting.

## Build & Installation
```bash
git clone https://github.com/rizkhan1226-prog/the-other-side-official.git
cd the-other-side-official
gradle :app:assembleDebug --stacktrace --no-daemon
```
Output APK: `app/build/outputs/apk/debug/app-debug.apk`

> **Note:** This release is a CI-built **debug APK** signed with a temporary runner-generated debug keystore for testing purposes (not a Google Play production build).
