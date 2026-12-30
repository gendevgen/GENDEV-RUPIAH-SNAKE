# GENDEV RUPIAH SNAKE (Android)

Game arcade ular 2D **100% offline** bertema uang Rupiah virtual bergaya kartun yang lucu, cepat, dan penuh kejutan — lengkap dengan bot AI manusiawi, ekonomi Wallet & Bank, toko item kocak, kombinasi rahasia, event arena acak, 6 mode permainan, koleksi skin & pet, serta penyimpanan lokal SQLite (Room).

> **Catatan**: Seluruh ilustrasi uang di dalam game adalah mata uang virtual bergaya kartun untuk hiburan semata dan bukan uang asli maupun alat pembayaran sah.

## Fitur Utama
- **Engine 60Hz Native**: Simulasi fixed-timestep, spatial partitioning, collision akurat, object pooling partikel.
- **Rupiah Food System**: Rp5.000, Rp10.000, Rp20.000, Rp50.000, Rp100.000 dengan efek kilau & kelangkaan seimbang.
- **Wallet vs. Bank**: Uang pertandingan masuk Wallet (sebagian jatuh saat kalah), simpan ke Bank permanen yang aman dari AI.
- **AI Manusiawi (Behavior Tree + Utility AI)**: 8 kepribadian (Pemula, Penjelajah, Pemburu, Defensif, Agresif, Licik, Profesional, Master), dynamic difficulty adil, inventaris bot, dan memori rival permanen.
- **12 Item Lucu + 4 Kombinasi Rahasia**: Super Dash, Money Vacuum, Ghost Chaos, dan Super Punch.
- **4 Event Arena Acak**: Money Rain, Golden Treasure, Danger Zone, Lucky Meteor.
- **6 Mode Permainan**: Classic, Chaos, Giant Battle, Survival, Team Battle, dan Boss Battle (Naga Sultan).
- **Progres Offline**: Skin, pet companion, achievement, daily challenge lokal, statistik, leaderboard, profil, dan ringkasan replay.
- **Kontrol Fleksibel**: Virtual joystick Android, touch steering, dan dukungan keyboard/D-pad.

## GitHub Actions CI/CD & Release Otomatis
Workflow berada di `.github/workflows/android-release.yml` dan berjalan otomatis pada setiap push ke `main`/`master` serta `workflow_dispatch`:
- Menggunakan **JDK 21 (Temurin)** dan Android SDK bawaan `/usr/local/lib/android/sdk`.
- Menggunakan **Gradle 9.3.1** via `gradle/actions/setup-gradle@v4`.
- Menjalankan unit test & Robolectric (`gradle :app:testDebugUnitTest --no-daemon`).
- Meningkatkan versi otomatis dari file `VERSION` (format `v1.0.0-build.001` → `002` → `003`) dan membuat Git tag unik otomatis.
- Memeriksa GitHub Secrets (`SIGNING_KEYSTORE_BASE64`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_PASSWORD`) dengan fallback keystore CI sementara jika secrets belum disetel.
- Membuild Release APK & Debug APK lengkap dengan checksum **SHA-256**.
- Mengunggah artefak ke **Actions Artifacts** dan mempublikasikan ke **GitHub Releases**.

## Build Lokal
```bash
gradle :app:testDebugUnitTest --no-daemon
gradle :app:assembleDebug :app:assembleRelease --no-daemon
```
