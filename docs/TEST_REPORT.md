# Test Report

## 1. Automated Tests Included in Project
- **Unit Tests (`app/src/test/java/com/yaseenlibrary/print/`):**
  - `PaperSizeAndRangeTest.kt`: Verifies A5 Portrait (148×210 mm), A5 Landscape (210×148 mm), `iso_a5_148x210mm` IPP mapping, custom paper bounds validation, and page range parsing.
  - `IppProtocolAndIpTest.kt`: Verifies IPv4/hostname/port validation, IPP 2.0 `Get-Printer-Attributes` binary packet construction, and IPP capability parsing for A5, color, duplex, and trays.
- **Instrumentation Tests (`app/src/androidTest/java/com/yaseenlibrary/print/`):**
  - `DatabaseAndSettingsTest.kt`: Verifies Room `PrinterDao` persistence and default printer selection.

## 2. Execution Status
- **Environment Limitation:** The generation sandbox has OpenJDK 17 but no Android SDK, Gradle distribution cache, or physical printer hardware.
- **Unit / Integration / Emulator / Physical Device / Physical Printer Tests:** **NOT EXECUTED** in this sandbox. Run `./gradlew test connectedAndroidTest` in Android Studio and verify physical printing against target TA/UTAX and IPP printers before release.
