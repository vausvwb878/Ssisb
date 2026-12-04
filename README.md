# filepath: README.md
# OneMusic

Aplikasi pemutar musik Android dengan Kotlin + Rust (JNI/cargo-ndk).

## Struktur
- `app/` — Modul aplikasi Android (Kotlin, Jetpack Compose, Media3 ExoPlayer, Hilt, Coil).
- `rust/` — Library native (rusqlite, JNI) untuk database lokal, pencarian fuzzy, parser LRC, dan equalizer ringan.
- `scripts/build-rust.sh` — Skrip build native untuk `arm64-v8a` dan `armeabi-v7a`.

## Persyaratan
- Android Studio Iguana atau lebih baru
- Android SDK 34
- NDK terinstal via SDK Manager
- Rust dengan target Android:
  