# مكتبة ياسين | Yaseen Library Print

Native Android mobile printing application (`com.yaseenlibrary.print`) built with Kotlin, Jetpack Compose, Material 3, Room, DataStore, IPP/IPPS/LPD/RAW, USB OTG, and Android Print Framework.

## Build & APK Generation Instructions

> **Note:** This project was authored in an environment without an installed Android SDK or internet access, so pre-compiled APKs are not bundled. Follow these steps in Android Studio or CLI with Android SDK 35 installed to compile both Debug and Release APKs:

### Option A: Android Studio
1. Open the `YaseenLibraryPrint` folder in **Android Studio (Ladybug / Meerkat or newer)**.
2. Allow Gradle Sync to download dependencies (`AGP 8.7.3`, `Kotlin 2.0.21`, `Compose BOM 2024.12.01`, `Room 2.6.1`, `DataStore 1.1.1`).
3. **Debug APK:** `Build > Build Bundle(s) / APK(s) > Build APK(s)`
   - Output: `app/build/outputs/apk/debug/app-debug.apk`
4. **Signed Release APK:** `Build > Generate Signed Bundle / APK... > APK`
   - Output: `app/build/outputs/apk/release/app-release.apk`

### Option B: Command Line (with Android SDK & Gradle)
```bash
export ANDROID_HOME=/path/to/android/sdk
# Debug APK
./gradlew assembleDebug

# Signed Release APK (set keystore env vars first)
export YASEEN_KEYSTORE_PATH=/path/to/release.jks
export YASEEN_KEYSTORE_PASSWORD=your_store_pass
export YASEEN_KEY_ALIAS=yaseen_key
export YASEEN_KEY_PASSWORD=your_key_pass
./gradlew assembleRelease
```

## Architecture
- `core/`: Error taxonomy (18 bilingual `PrintErrorType` cases), IP/port validation, `NetworkMonitor`, version-aware permissions, `LocaleHelper` (AR/EN RTL/LTR), `TempFileManager`.
- `domain/`: `PaperSize` (A3, A4, A5, A6, Letter, Legal, Custom), `PrinterInfo`, `PrinterCapabilities`, `PrintJobConfig`, `PrintingProfile`.
- `data/`: Room (`AppDatabase` with 5 entities + 6 pre-seeded profiles) and `SettingsDataStore`.
- `printer/`: `NsdPrinterDiscovery`, `IppClient` (RFC 8010/8011), `LpdClient`, `RawSocketClient`, `PrinterCapabilityParser`, `UsbPrinterManager`, modular `PrinterAdapter`s.
- `printing/`: `MediaSizeMapper`, `PageRangeParser`, `PrintingEngine`.
- `documents/`: `DocumentBrowserManager` (SAF), `PdfProcessor` (`PdfRenderer` + `PdfDocument` A5/A4/A3 re-layout), `ImageProcessor`, `OfficeDocumentParser` (OOXML `.docx`/`.xlsx`/`.pptx` + `.txt`).
- `ui/`: Material 3 theme, 28 Compose screens, `YaseenNavHost`, `MainViewModel`.
