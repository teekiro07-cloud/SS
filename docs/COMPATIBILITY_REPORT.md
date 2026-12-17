# Android & Hardware Compatibility Report

- **Minimum SDK:** Android 10 (API 29)
- **Compile & Target SDK:** Android 15 (API 35), compatible with Android 16 (API 36)
- **Supported Android Versions:** Android 10, 11, 12, 12L, 13, 14, 15, 16+
- **Processor ABIs:** Pure Kotlin / AndroidX dependencies with zero third-party native `.so` binaries—compatible with **armeabi-v7a (ARM 32-bit)**, **arm64-v8a (ARM 64-bit)**, **x86**, and **x86_64**.
- **Permissions by Version:**
  - API 29–32: `ACCESS_FINE_LOCATION` for Wi-Fi/NSD discovery.
  - API 33+: `NEARBY_WIFI_DEVICES` (`neverForLocation`) and `POST_NOTIFICATIONS`.
  - Storage: Android Storage Access Framework (`OpenDocument` / `OpenMultipleDocuments`)—no broad `MANAGE_EXTERNAL_STORAGE` required.
