# Caspian

A local-first productivity suite for desktop browsers and Android that keeps long AI conversations responsive, adds consistent media playback speed controls, and exports clean conversation transcripts.

<p align="center">
  <img src="assets/images/caspian-store-banner.svg" width="100%" alt="Caspian is live on Firefox Add-ons and Microsoft Edge Add-ons" />
</p>

<p align="center">
  <a href="https://addons.mozilla.org/en-US/firefox/addon/caspian-fox-extension/">
    <img src="https://img.shields.io/badge/Firefox_Add--ons-Install_Caspian-orange?style=for-the-badge&logo=firefox-browser&logoColor=white" alt="Install on Firefox Add-ons" />
  </a>
  <a href="https://microsoftedge.microsoft.com/addons/detail/caspian-ai-chat-pruner/anjpcpgciahadfjgpgjhnemlomkojkfc">
    <img src="https://img.shields.io/badge/Microsoft_Edge_Add--ons-Install_Caspian-087b8e?style=for-the-badge" alt="Install on Microsoft Edge Add-ons" />
  </a>
</p>

<p align="center">
  <a href="https://github.com/code4nigel/Caspian/releases">
    <img src="https://img.shields.io/github/v/release/code4nigel/Caspian?style=for-the-badge&color=0284c7" alt="GitHub Release" />
  </a>
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/License-All_Rights_Reserved-slate?style=for-the-badge" alt="License: All Rights Reserved" />
  </a>
</p>

Caspian is available as a browser extension for **Mozilla Firefox** and **Chromium-based browsers**, and as **Caspian Flow**, a browser-first Android application. Everything runs locally on your device without analytics, telemetry, or external servers.

Install Caspian directly from **[Firefox Add-ons](https://addons.mozilla.org/en-US/firefox/addon/caspian-fox-extension/)** or **[Microsoft Edge Add-ons](https://microsoftedge.microsoft.com/addons/detail/caspian-ai-chat-pruner/anjpcpgciahadfjgpgjhnemlomkojkfc)** for automatic updates through your browser.

---

## Platforms Overview

| Platform | Current Version | Distribution | Notes |
| :--- | :--- | :--- | :--- |
| **Firefox Extension** | `v6.4.7` | [Firefox Add-ons (AMO)](https://addons.mozilla.org/en-US/firefox/addon/caspian-fox-extension/) or [GitHub Releases](https://github.com/code4nigel/Caspian/releases) | Signed store builds with automatic updates; Firefox 128+ |
| **Microsoft Edge Extension** | `v6.4.7` | [Microsoft Edge Add-ons](https://microsoftedge.microsoft.com/addons/detail/caspian-ai-chat-pruner/anjpcpgciahadfjgpgjhnemlomkojkfc) | Store install with automatic updates |
| **Chromium Extension** | `v6.4.7` | Unpacked from [GitHub Releases](https://github.com/code4nigel/Caspian/releases) | Supports Chrome, Edge, Brave, Opera, Vivaldi, and Arc |
| **Caspian Flow (Android)** | `v1.3.56-BetaC` | [GitHub Releases](https://github.com/code4nigel/Caspian/releases) or [Obtainium](#updates) | Browser-first Android app; requires Android 8.0 (API 26) or newer |

*Note: Earlier Android tracks (`Caspian Mobile` and legacy `Beta A` / `Beta B` builds) are in maintenance/archive status and remain available on [GitHub Releases](https://github.com/code4nigel/Caspian/releases). Active mobile development is focused on Caspian Flow.*

---

## What's Shared Across Desktop & Android

Both the browser extensions and Caspian Flow share the same core workflow tools:

1. **AI Chat DOM Pruning (ChatGPT & Gemini)**
   Long AI threads slow down typing and scrolling because thousands of message elements stay active in the page layout. Caspian hides off-screen turns using lightweight display rules so input stays responsive while your full conversation remains intact in memory.
2. **Media Playback Speed Control**
   Adjust HTML5 `<video>` and `<audio>` playback rates smoothly across websites without waiting for site-specific player menus.
3. **Offline Transcript Exporter**
   Save ChatGPT and Gemini conversations locally in clean formats: styled HTML/PDF (with math and code formatting), Markdown (`.md`), Plain Text (`.txt`), or Word-compatible `.doc`.
4. **Local-First Privacy**
   All pruning, media controls, and transcript exports run locally in your browser or app container. No prompts, browsing history, or usage analytics leave your device.

---

## Desktop Extensions (Firefox & Chromium)

### Features Specific to Desktop

- **RippleFrame (Scrolling Screenshot & Annotation Studio)**: Capture full-page screenshots while holding sticky headers in place, then crop, blur or pixelate sensitive fields, apply solid blackout boxes, draw shapes/arrows/highlights, and export to `PNG`, `JPG` (with quality control), or `PDF`.
- **Universal Flow Speed**: Fine-grained `0.25x` to `5.0x` playback speed control with customizable keyboard shortcuts, an A/B speed toggle (`Alt + S`), a customizable speed cycle (`Alt + D`), step controls (`[` and `]`), an optional toolbar icon badge, and an on-screen indicator. Shortcuts pause automatically when typing in text fields.
- **YouTube Feed Customisation**: Off by default. When enabled, lets you cap the number of videos shown on the YouTube homepage (in multiples of 3, from `3` to `30`, or `All`) and adds a 1-click "Not interested" button on video thumbnails.
- **Temporary Chat Vault**: Detects temporary or guest sessions on ChatGPT and Gemini so you can save them into your account history before closing the tab.
- **Settings Backup & Migration**: Export and import your theme accents, chat pruning limits, YouTube preferences, and Flow Speed shortcuts as a `.json` file.

### Screenshots

These screenshots show the shared desktop interface, including the controls and themes available on Firefox and Microsoft Edge.

<p align="center">
  <a href="https://addons.mozilla.org/en-US/firefox/addon/caspian-fox-extension/">
    <img src="assets/images/amo-showcase/1_ai_chat_pruner.png" width="95%" alt="Chat Message Limit controls and per-site pruning switches for ChatGPT and Gemini" />
  </a>
</p>

<p align="center">
  <a href="https://addons.mozilla.org/en-US/firefox/addon/caspian-fox-extension/">
    <img src="assets/images/amo-showcase/2_universal_flow_speed.png" width="95%" alt="Flow Speed presets, keyboard shortcuts, and on-screen indicator settings" />
  </a>
</p>

<p align="center">
  <a href="https://addons.mozilla.org/en-US/firefox/addon/caspian-fox-extension/">
    <img src="assets/images/amo-showcase/3_youtube_feed_cleaner.png" width="95%" alt="YouTube Customisation off by default and enabled with a 12-video limit" />
  </a>
</p>

<p align="center">
  <a href="https://addons.mozilla.org/en-US/firefox/addon/caspian-fox-extension/">
    <img src="assets/images/amo-showcase/4_rippleframe_and_vault.png" width="95%" alt="RippleFrame editor showing an annotated capture alongside PNG, JPG, and PDF export options" />
  </a>
</p>

<p align="center">
  <a href="https://addons.mozilla.org/en-US/firefox/addon/caspian-fox-extension/">
    <img src="assets/images/amo-showcase/5_modern_adaptive_ui.png" width="95%" alt="Caspian Settings with custom accents in Light and OLED dark themes" />
  </a>
</p>

### Desktop Installation

#### Mozilla Firefox

Choose between the official store listing or loading a release package directly:

- **Method 1: Firefox Add-ons Store (Recommended)**
  1. Open the [Caspian page on Mozilla Add-ons (AMO)](https://addons.mozilla.org/en-US/firefox/addon/caspian-fox-extension/).
  2. Click **Add to Firefox** and confirm the permission prompt.
  3. Updates install automatically in the background once approved by Mozilla.

- **Method 2: GitHub Release Sideload (`about:debugging`)**
  Useful if you want a newly published GitHub release before store review completes, or if you are testing local changes:
  1. Download the Firefox ZIP from [GitHub Releases](https://github.com/code4nigel/Caspian/releases), or package it locally from [`caspian-extensions/firefox`](caspian-extensions/firefox) and [`caspian-extensions/core`](caspian-extensions/core) using `python scripts/release_pipeline.py package-extensions`.
  2. Open `about:debugging#/runtime/this-firefox` in Firefox.
  3. Click **Load Temporary Add-on...** and select the downloaded ZIP archive or the unpacked `manifest.json`.

#### Microsoft Edge

1. Open the [Caspian page on Microsoft Edge Add-ons](https://microsoftedge.microsoft.com/addons/detail/caspian-ai-chat-pruner/anjpcpgciahadfjgpgjhnemlomkojkfc).
2. Click **Get** and confirm the permission prompt.
3. Pin Caspian to the toolbar for quick access. Edge installs updates automatically after Microsoft approves them.

#### Chromium Browsers (Manual Installation)

Use these steps for Chrome, Brave, Opera, Vivaldi, Arc, or to test a local build in Edge.

1. Download the Chromium ZIP from [GitHub Releases](https://github.com/code4nigel/Caspian/releases) (or package it locally with `python scripts/release_pipeline.py package-extensions`).
2. Extract the archive to a permanent folder on your computer.
3. Open your browser's extensions page (`chrome://extensions`, `edge://extensions`, or `brave://extensions`).
4. Turn on **Developer mode**.
5. Click **Load unpacked** and select the extracted folder containing `manifest.json`.
6. Pin Caspian to your toolbar for quick access.

---

## Android Application (Caspian Flow)

### Features Specific to Caspian Flow

Caspian Flow is built around a full multi-tab mobile browser rather than fixed site wrappers, giving you direct access to any website alongside Caspian's tools:

- **Omnibox Multi-Tab Browser**: Browse any website, search engine, or AI service with multi-tab switching, private browsing tabs, and configurable top or bottom toolbar layout.
- **Draggable Floating Action Pod & Control Sheet**: Moveable on-screen trigger with customizable shapes (`Squircle`, `Rounded`, `Circle`, `Full Square`) that opens a snap-height bottom control sheet (`55vh`, `75vh`, `90vh`, `100vh`) for pruning controls (`1`, `3`, `5`, `8`, `15`, or `All`), turn navigation, and exports.
- **Caspian Casks (Session Vaults)**: Isolated cookie and storage containers (`Caspian`, `Pacific`, `Atlantic`, `Arctic`, `Coral`, `Abyss`) so you can keep multiple AI accounts signed in separately and switch in one tap.
- **YouTube Floating Remote**: Quick overlay controls for playback speed (`0.25x` to `2.0x`) and video resolution.
- **Speech-to-Text Dictation**: Long-press the floating pod to dictate prompts using either Android's native speech recognizer or optional downloadable offline Whisper voice packs.
- **Built-in PDF Viewer & Reader Mode**: View PDFs locally via bundled PDF.js and switch articles into a clean reader layout.
- **In-App Updater**: Check GitHub Releases, view changelogs, and download APK updates directly inside Settings.

### Screenshots

<p align="center">
  <img src="assets/images/caspian-flow/Flow_engine_example.jpg" width="31%" alt="Caspian Flow Engine Dashboard" />
  <img src="assets/images/caspian-flow/Flow_tab_example.jpg" width="31%" alt="Caspian Flow Tabs Manager" />
  <img src="assets/images/caspian-flow/Flow_settings_example.jpg" width="31%" alt="Caspian Flow Settings and Customization" />
</p>
<p align="center">
  <img src="assets/images/caspian-flow/Flow_chat_AI_example.jpg" width="31%" alt="Caspian Flow AI Chat Interface" />
  <img src="assets/images/caspian-flow/Flow_google_example.jpg" width="31%" alt="Caspian Flow Google Search View" />
  <img src="assets/images/caspian-flow/Flow_Youtube_example.jpg" width="31%" alt="Caspian Flow YouTube Floating Remote" />
</p>

### Android Installation & Updates

#### Installing the APK

1. Download the latest `Caspian-Flow-*.apk` from [GitHub Releases](https://github.com/code4nigel/Caspian/releases).
2. Open the `.apk` file on your device (requires Android 8.0 / API 26 or newer).
3. If prompted, allow your browser or file manager to install apps from unknown sources, then tap **Install**.

Optional permissions requested only when you use related features:
- **Microphone**: Used only for speech-to-text dictation.
- **Storage / Downloads**: Used to save exported transcripts and downloaded files.

<a id="updates"></a>
#### Keeping Caspian Flow Updated

- **Option 1: In-App Updater**
  Open **Settings** inside Caspian Flow to check [GitHub Releases](https://github.com/code4nigel/Caspian/releases), read the changelog, and install updates in one tap.

- **Option 2: Obtainium**
  If you track open releases through [Obtainium](https://github.com/ImranR98/Obtainium):
  1. Install Obtainium from its [official repository](https://github.com/ImranR98/Obtainium).
  2. Import [`obtainium/Caspian_Obtainium_Setup_V2.json`](obtainium/Caspian_Obtainium_Setup_V2.json) via **Settings -> Import/Export -> Import configuration**.

---

## Privacy & Permissions

- **Zero Telemetry**: Caspian does not collect analytics, usage metrics, prompts, responses, or browsing history.
- **No Background Servers**: Outbound network requests only happen when you open websites you navigate to, manually check for app updates on GitHub, or download an optional offline voice pack.
- **Browser Extension Permissions**:
  - `storage` / `unlimitedStorage`: Saves your local preferences, theme choices, and shortcut settings.
  - `activeTab` / `scripting`: Captures pages for RippleFrame and applies DOM pruning or playback speed controls.
  - `downloads` / `tabs`: Saves exported transcripts and screenshots locally and opens the RippleFrame editor tab.
  - Host permissions (`chatgpt.com`, `gemini.google.com`, `youtube.com`, `<all_urls>`): Enables chat pruning on AI sites and optional media speed control across sites where you use it.

---

## License & Third-Party Notices

- **License**: Copyright &copy; 2026 **Shivanshu Yadav** (`@code4nigel`). **All rights reserved.** Source code is provided for viewing and personal non-commercial use only; see [LICENSE](LICENSE) for full terms.
- **Third-Party Software**: Open-source libraries, runtime components, and external tools used or referenced by Caspian are listed in [THIRD_PARTY.md](THIRD_PARTY.md).

---

<div align="center">
  <p>
    <img src="caspian-extensions/core/icon128.png" width="48" height="48" alt="Caspian Logo" />
  </p>
  <p><strong>Caspian</strong> &mdash; Fast, local-first tools for AI chats and web media.</p>
  <p>
    Created by <strong><a href="https://github.com/code4nigel">Shivanshu Yadav (@code4nigel)</a></strong>
  </p>
  <p>
    <a href="https://github.com/code4nigel/Caspian/stargazers">
      <img src="https://img.shields.io/github/stars/code4nigel/Caspian?style=social" alt="GitHub Stars" />
    </a>
    &nbsp;
    <a href="https://github.com/code4nigel/Caspian/issues">
      <img src="https://img.shields.io/badge/Support-GitHub_Issues-0284c7?style=flat-square&logo=github" alt="GitHub Issues" />
    </a>
    &nbsp;
    <a href="https://addons.mozilla.org/en-US/firefox/addon/caspian-fox-extension/">
      <img src="https://img.shields.io/badge/Firefox-Add--ons-orange?style=flat-square&logo=firefox" alt="Firefox Add-ons" />
    </a>
    &nbsp;
    <a href="https://microsoftedge.microsoft.com/addons/detail/caspian-ai-chat-pruner/anjpcpgciahadfjgpgjhnemlomkojkfc">
      <img src="https://img.shields.io/badge/Microsoft_Edge-Add--ons-087b8e?style=flat-square" alt="Microsoft Edge Add-ons" />
    </a>
  </p>
  <p>
    <sub><a href="LICENSE">All Rights Reserved</a> &bull; <a href="THIRD_PARTY.md">Third-Party Notices</a> &bull; Copyright &copy; 2026 Shivanshu Yadav</sub>
  </p>
</div>
