# Third-Party Notices and Attribution

Caspian includes, builds against, or references the following third-party libraries, tools, and services. All third-party components remain the property of their respective authors and are governed by their own licenses.

---

## Bundled and Runtime Libraries

| Component | Used In | License | Source / Notes |
| :--- | :--- | :--- | :--- |
| **Mozilla GeckoView** (`org.mozilla.geckoview:geckoview`) | Caspian Flow (Android) | MPL-2.0 | Embedded browser engine ([Mozilla GeckoView](https://firefox-source-docs.mozilla.org/mobile/android/geckoview/)) |
| **Mozilla PDF.js** (`pdf.min.js`, `pdf.worker.min.js`, `pdf_viewer.min.css`) | Caspian Flow (Android) | Apache-2.0 | Bundled in `caspian-apks/caspian-flow/app/src/main/assets/pdfjs/` ([mozilla/pdf.js](https://github.com/mozilla/pdf.js)) |
| **AndroidX Libraries** (`core`, `appcompat`, `browser`, `webkit`, `cardview`, `documentfile`, `media`, `dynamicanimation`) | Caspian Flow & Legacy Android APKs | Apache-2.0 | Jetpack Android support libraries ([developer.android.com/jetpack/androidx](https://developer.android.com/jetpack/androidx)) |
| **Material Components for Android** (`com.google.android.material:material`) | Caspian Flow & Legacy Android APKs | Apache-2.0 | UI components ([material-components/material-components-android](https://github.com/material-components/material-components-android)) |
| **Google ML Kit Text Recognition** (`com.google.android.gms:play-services-mlkit-text-recognition`) | Caspian Flow (Android) | Google APIs Terms of Service / Android SDK License | On-device OCR support ([developers.google.com/ml-kit](https://developers.google.com/ml-kit)) |
| **KaTeX** (`katex@0.16.8` / `0.16.9`) | Desktop Extensions (HTML / PDF / DOC exports) | MIT | Referenced via jsDelivr in exported transcript documents for client-side math rendering ([katex.org](https://katex.org/)) |
| **OpenAI Whisper Models** (Tiny / Base on-device packs) | Caspian Flow (Android, optional download) | MIT | Optional downloadable offline speech-to-text model packs ([openai/whisper](https://github.com/openai/whisper)) |

---

## Testing and Build Dependencies

| Component | Used In | License | Source / Notes |
| :--- | :--- | :--- | :--- |
| **JUnit 4** (`junit:junit`) | Caspian Flow (Android tests) | EPL-1.0 | Unit testing framework ([junit.org/junit4](https://junit.org/junit4/)) |
| **Mockito** (`org.mockito:mockito-core`) | Caspian Flow (Android tests) | MIT | Mocking framework for unit tests ([site.mockito.org](https://site.mockito.org/)) |
| **JSON-java** (`org.json:json`) | Caspian Flow (Android tests) | JSON License | JSON parsing in unit tests ([stleary/JSON-java](https://github.com/stleary/JSON-java)) |
| **AndroidX Test** (`ext:junit`, `runner`, `rules`) | Caspian Flow (Android instrumentation tests) | Apache-2.0 | Android instrumentation test runner and rules |

---

## External Tools and Services Referenced

| Tool / Service | Purpose | License | Source / Notes |
| :--- | :--- | :--- | :--- |
| **Obtainium** | Optional Android release tracker and updater | GPL-3.0 | Configuration template provided at [`obtainium/Caspian_Obtainium_Setup_V2.json`](obtainium/Caspian_Obtainium_Setup_V2.json) ([ImranR98/Obtainium](https://github.com/ImranR98/Obtainium)) |
| **Shields.io** | Status badges in `README.md` | CC0-1.0 | Badge rendering service ([shields.io](https://shields.io/)) |

---

## Trademarks

Product names, logos, and trademarks mentioned in documentation or UI compatibility labels—including ChatGPT (OpenAI), Google Gemini, YouTube, Google Chrome, Mozilla Firefox, and Android—belong to their respective owners and are used solely to describe compatibility.
