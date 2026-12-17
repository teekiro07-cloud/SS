# Known Limitations

1. **Legacy Binary Office Formats (`.doc`, `.xls`, `.ppt`):** Modern OOXML formats (`.docx`, `.xlsx`, `.pptx`) and `.txt` are parsed offline via pure-Kotlin `ZipInputStream` + `XmlPullParser` and rendered to PDF. Legacy binary OLE2 formats (`.doc`, `.xls`, `.ppt`) are explicitly flagged with a clear user warning instead of distorting or failing silently.
2. **LPD & RAW (Port 9100) Status Reporting:** LPD (RFC 1179) and RAW TCP 9100 do not support printer capability queries or job completion confirmation. Jobs submitted over LPD/RAW report `UNKNOWN` completion status with an explanatory note. Direct PDF over RAW 9100 requires the target printer to support PJL/PDF passthrough.
3. **TA/UTAX Model Coverage:** Direct printing relies on standard IPP/IPPS/LPD/RAW. Models requiring proprietary PDL/driver rendering without PDF/IPP support should be printed via the built-in **Android System Print Service** fallback with the vendor's Android Print Plugin installed.
4. **APK Compilation:** APKs must be compiled in an environment with Android SDK 35 and Gradle network access.
