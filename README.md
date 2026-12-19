# Kala Studio — Companion AI Interaktif Multi-Persona (V1 Standalone)

Aplikasi Android (Kotlin, Jetpack Compose, Material 3) untuk percakapan dua arah (teks & suara) dengan AI multi-persona, suara beremosi, lip-sync PCM real-time, avatar rigged offline, simulator event penonton/gift, dan mode **Clean Stage (Chroma Key)** siap tangkap layar.

## Arsitektur 5 Lapisan Modular

1. **Input Layer (`input/`):** Implementasi `MessageSource` — `ManualTextMessageSource`, `SttMessageSource` (`SpeechRecognizer` `id-ID`), dan `SimulatorMessageSource` (Join / Tap-Tap / Gift Kecil & Besar). Siap menerima `TikTokLiveMessageSource` pada V2 tanpa mengubah inti aplikasi.
2. **Orchestrator (`brain/Orchestrator.kt`):** Antrean prioritas (`PriorityQueue`), cooldown, auto-routing mention persona, cek cache audio lokal (0 kuota API), dan *shared memory* 8 giliran terakhir.
3. **Brain Engine (`brain/`):** `LlmRouter` dengan rantai fallback otomatis (`Cerebras -> Gemini -> OpenRouter :free -> Groq`, timeout 5.5 detik) dan `JsonSanitizer` tahan error.
4. **Voice Engine (`voice/`):** L1 Local Audio Cache -> L2 Edge-TTS neural gratis Indonesia -> L3 Gemini TTS beremosi / Android `TextToSpeech` fallback (pitch & speed per persona). Seluruh audio diputar lewat **Media3 ExoPlayer** + `LipSyncAudioProcessor` (`BaseAudioProcessor` untuk RMS + viseme 3-pita tanpa izin `RECORD_AUDIO`).
5. **Avatar & Stage UI (`avatar/`, `assets/vrm_stage/`, `ui/`):** Kontrak `AvatarController` (`VrmWebViewController` via `WebViewAssetLoader` + `RiveAvatarController` adapter). Dilengkapi interpolasi 6 emosi, kedipan acak, napas halus, micro head-sway, gestur, FPS limiter (30/60), serta mode Clean Stage Chroma Key.

## Build APK Release via GitHub Actions

Workflow siap pakai berada di [`.github/workflows/build-release-apk.yml`](.github/workflows/build-release-apk.yml).

1. Push seluruh isi folder `companion-ai/` ke repository GitHub baru (branch `main`).
2. Masuk ke tab **Actions** di repository GitHub Anda -> workflow **Build Release APK** otomatis berjalan.
3. Setelah selesai, unduh artifact **`companion-ai-release-apk`**.

### Opsional: Signing dengan Release Keystore Pribadi

Jika belum mengatur secret, GitHub Actions otomatis menandatangani APK release dengan konfigurasi debug agar tetap langsung bisa di-install. Untuk production signing, tambahkan repository secrets berikut:

- `KEYSTORE_BASE64`: isi file `.jks` yang di-encode Base64 (`base64 -w 0 release.jks`)
- `KEYSTORE_PASSWORD`: password keystore
- `KEY_ALIAS`: alias key
- `KEY_PASSWORD`: password key

## Keamanan (Zero Hardcoded Secrets)

- Tidak ada API Key yang ditanam di source code maupun APK.
- API Key dimasukkan lewat tab **Setelan** dan disimpan terenkripsi lokal memakai **Android Keystore (AES-256-GCM)**.
- `backup_rules.xml` mengecualikan file key terenkripsi dari backup cloud.
