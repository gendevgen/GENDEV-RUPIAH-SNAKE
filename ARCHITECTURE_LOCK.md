# ARCHITECTURE_LOCK.md — GENDEV RUPIAH SNAKE (Android Native)

## Platform & Stack Contract
This project targets **Android Native APK** built and verified directly inside Android Studio / AI Studio Build and GitHub Actions CI/CD.

- **Language**: Kotlin (exclusively)
- **UI Framework**: Jetpack Compose + Material Design 3
- **2D Game Renderer**: Hardware-accelerated Jetpack Compose `Canvas` with spatial culling & quality presets (Low / Medium / High)
- **Game Engine Core**: Pure Kotlin fixed-timestep **60 Hz** simulation engine (`com.example.game.engine`), completely decoupled from UI and rendering
- **AI Architecture**: Behavior Tree + Utility AI (`com.example.game.ai`) with 8 distinct personalities, human-like reaction delay, perception limits, rival memory, economy, and dynamic difficulty adjustment
- **Local Persistence**: Room SQLite (`com.example.data`) — 100% offline-first, zero network or cloud dependency
- **Audio Engine**: Procedural offline SFX synthesizer (`com.example.audio`) via Android `AudioTrack` (zero external MP3 bloat)
- **Build System**: Gradle Kotlin DSL (`9.3.1`), JDK 21 (Temurin), AGP `9.1.1`
- **CI/CD**: GitHub Actions (`.github/workflows/android-release.yml`) with auto-versioning from `VERSION`, unique Git tags, SHA-256 checksums, and GitHub Releases

## Note on Original Spec
The master design brief referenced Tauri 2 + Rust + TypeScript + PixiJS. Because this build environment targets native Android APKs directly via Gradle/Kotlin/Compose, the exact same modular architecture and strict separation of concerns (Simulation Core ↔ AI ↔ Economy ↔ Items ↔ Arena Events ↔ Rendering ↔ Local SQLite Storage ↔ UI) are implemented natively in Kotlin so the app compiles, installs, runs in the Android emulator, and builds cleanly via GitHub Actions Release CI/CD.

## Module Boundaries
- `com.example.game.model` — Immutable enums, catalogs (Rupiah denominations, 12 items, 4 secret combos, 6 modes, skins, pets, achievements, bosses)
- `com.example.game.engine` — Fixed-timestep 60Hz loop, spatial hash grid, snake kinematics, collision physics, object pooling, particles, replay buffer
- `com.example.game.ai` — Behavior Tree + Utility AI, 8 personalities, rival memory, difficulty director, bot economy & item usage, boss patterns
- `com.example.game.events` — Arena random events (Money Rain, Golden Treasure, Danger Zone, Lucky Meteor)
- `com.example.data` — Room SQLite entities, DAOs, database singleton, repository
- `com.example.audio` — Procedural cartoon SFX generator
- `com.example.ui.theme` — Material 3 theme, Fredoka & Plus Jakarta Sans typography, color tokens
- `com.example.ui.render` — Stylized cartoon Rupiah bills, snakes, hats/crowns, pets, item FX, minimap, arena background
- `com.example.ui.screens` — Main menu, arena HUD, mode selector, shop, inventory/combos, collection, achievements, stats/rivals/leaderboard, settings, pause, results
- `com.example.ui.viewmodel` — StateFlow orchestration between engine, repository, audio, and Compose screens
