| **English** | [Português(Brasil)](README.pt-BR.md)

# WaEnhancer
<div align="center">
  <p><strong>WaEnhancer is a standalone Zygisk module that enhances your WhatsApp experience.</strong></p>
  <p><strong>Warning:</strong> This module is intended for educational purposes only, you may have problems with your WhatsApp account, risk of banning! Use it at your own risk.</p>
  <p>WaEnhancer is under active development, so bugs and crashes can happen. If you encounter a problem, please <a href="https://github.com/BhargavPalan/WaEnhancerZygisk/issues">open an issue</a>.</p>
</div>

---

## Legal Disclaimer & Project Scope

To avoid any misunderstanding regarding the nature, goals, and scope of this project, we explicitly state that:

*   **Zero Proprietary Code:** This repository **DOES NOT** contain, host, or distribute any source code belonging to WhatsApp Inc., Meta Platforms, Inc., or any of their affiliates.
*   **No APK Distribution:** We **DO NOT** distribute, host, or provide links to modified WhatsApp binary files (APKs). The APKs generated in the GitHub Actions tab are strictly the WaEnhancer module itself, not a messaging application.
*   **No Piracy or Bypasses:** WaEnhancer **DOES NOT** bypass premium accounts or subscriptions, does not unlock paid features illegally, and does not facilitate any form of piracy.
*   **Security and Integrity:** This project **DOES NOT** provide tools to break, bypass, or weaken the encryption, security, or server infrastructure of WhatsApp.
*   **User Responsibility:** This is an educational research project. The use of this tool is entirely at the end user's own risk. We are not responsible for any account bans or violations of third-party Terms of Service that the user may commit when using modifications on their own device.

All modifications are made dynamically in the memory of the user's own device through Zygisk, without tampering with the original application package.

---

## Main Features
<details closed>
  <summary>Privacy</summary>

- `Hide Forwarded Tag`
- `Remove Forward Limit`
- `Disable Pinned Chats Limit`
- `Freeze Last Seen`
- `Hide Status View`
- `Hide Blue Ticks`
- `Hide View Once and Audio Seen`
- `Hide Delivered`
- `Hide Typing`
- `Hide Recording Audio`
- `Disable View Once`
- `Send Blue Ticks upon Reply`
- `Delete for everyone on all messages`
- `Show Edited Message History`
- `Remove See More Button`
- `Anti Revoke Status`
- `Anti Revoke Message`
- `Anti Disappearing Messages`
- `Custom Privacy per Contact`
- `Ghost Mode`
- `Always Online`
- `Call Recording`
- `Call Privacy & Blocking`
- `Call Information`
- `Call Contact Whitelist/Blocklist`
- `Global Search`
- `Recover Deleted Messages`
</details>

<details closed>
  <summary>Home Screen</summary>

- `Show Name`
- `Show Bio`
- `Show DND Button`
- `Separate Groups`
- `Hide Archived Chats`
- `Show Online Dot in Conversation List`
- `Remove Channel Recommendations`
- `Hide Tabs on Home`
- `Enable IGStatus on Home Screen`
- `Filter Chats`
- `Wallpaper in Home Screen`
- `Show Chat Broadcast Icon`
- `List Animations`
- `Disable Channels`
</details>  

<details closed>
  <summary>General</summary>

- `Time in 12-Hour Format`
- `Seconds on Timestamp`
- `Buttons Stroke`
- `Menu Icons`
- `Outlined Icons`
- `New Settings Style`
- `Theme Mode Selection`
- `Lite Mode`
- `Force English`
- `Bootloader Spoofer`
- `Tasker Automation`
- `Show Toast on Contact Online`
- `Toast on Message Delete`
- `Toast on Viewed Message`
- `Google Translate Integration`
- `Double Click to React`
- `Custom Reaction Emoji`
- `Disable Auto Status`
- `Enable Copy Status`
- `Toast on Viewed Status`
</details>

<details closed>
  <summary>Media</summary>

- `Download Status`
- `Download View Once`
- `HD Quality Videos`
- `HD Quality Images`
- `Send videos in 60FPS`
- `Send videos in original resolution`
- `Increased Video Size Limit`
- `Disable Audio Sensor (Proximity)`
- `Audio Transcription`
- `Voice Note Speed Control`
- `Send Audio as Voice/Audio Note`
- `Enable Media Preview`
- `Custom Download Location`
- `Force Restore Cloud Backup`

</details>

<details closed>
  <summary>Customization</summary>

- `Colors Customization`
   - `Primary Color`
   - `Secondary Color`
   - `Background Color`
- `Bubble Colors Customization`
   - `Left Bubble Color`
   - `Right Bubble Color`
- `Wallpaper & Transparency Settings`
- `Hide Tabs`
- `Custom Filters and Theme`
- `Custom CSS Themes` ([customization guide](docs/Theme.md))
- `Custom DPI`
- `Theme Manager`
- `Animation Emojis`
- `New Context Menu UI`
- `Show Admin Group Icon`
- `Menu with Icons`
- `Status Style Customization`
- `Old Statuses UI`
- `Custom Colors for Text Status`
</details>

<details closed>
  <summary>Others</summary>

- `Selection of Call Type`
- `Confirmation to Send Sticker`
- `Disable Default Emojis`
- `Stamp Copied Messages`
</details>

## Installation

### Zygisk (Magisk, ZygiskNext, ReZygisk, KernelSU, FinaSU FolkZygisk, etc.)
WaEnhancer is a **standalone Zygisk module** and does not require LSPosed, Xposed, or YukiHook. It works with any Zygisk-compatible manager:

1. Ensure that your device is rooted and has a Zygisk-compatible manager installed:
   * [Magisk](https://github.com/topjohnwu/Magisk) with Zygisk enabled
   * [ZygiskNext](https://github.com/ZygiskNext/ZygiskNext)
   * [ReZygisk](https://github.com/ReZygisk/ReZygisk)
   * [KernelSU](https://kernelsu.org/) (Zygisk mode)
   * [FinaSU](https://github.com/LyraVoid/FinaSU) (built-in FolkZygisk engine)
2. Choose and download one of the Zygisk ZIPs from the [Releases](https://github.com/BhargavPalan/WaEnhancerZygisk/releases) page or the [Actions](https://github.com/BhargavPalan/WaEnhancerZygisk/actions) section:
   * `WaEnhancer-WhatsApp-*-zygisk.zip` — hooks WhatsApp only.
   * `WaEnhancer-Business-*-zygisk.zip` — hooks WhatsApp Business only.
   * `WaEnhancer-*-zygisk.zip` — hooks both WhatsApp and WhatsApp Business.
3. Flash the ZIP in your Zygisk manager as a module (for example: Magisk app -> Modules -> Install from storage -> select the ZIP).
4. The installer automatically installs the matching WaEnhancer app APK that is bundled under `apk/`. There is no need to extract or install it manually.
5. Reboot after enabling the module. WhatsApp will be enhanced on next launch.

Each module ZIP contains `module.prop`, the Zygisk native library for each ABI under `zygisk/`, the module dex files, and the matching APK under `apk/`.

### Releases and tags
Releases are published from tags named `v<version>` matching `moduleVersion` in `app/build.gradle.kts` (for example `v1.7.2`). Pushing such a tag runs the release workflow and publishes the APKs and all three Zygisk ZIP variants on the [Releases](https://github.com/BhargavPalan/WaEnhancerZygisk/releases) page. The in-app update checker reads the latest release and falls back to the highest version tag when no release exists.

### What gets installed
The APKs are strictly the WaEnhancer settings/module app, **not** a modified WhatsApp application. All modifications are made dynamically in the memory of WhatsApp on your device.

## Bootloop protection

WaEnhancer keeps a boot-attempt counter in its module directory and increases it during `post-fs-data` before the module is loaded. Once Android finishes booting (`sys.boot_completed=1`), `service.sh` clears the counter. If three boot attempts in a row do not complete, or `system_server` restarts three times during the same boot, the module writes `.wae_safe` and `disable` and stays inert.

State files live in `/data/adb/modules/com.wmods.wppenhacer/`:

| File | Meaning |
| --- | --- |
| `.wae_boot_count` | current boot attempt counter |
| `.wae_framework_restarts` | `system_server` restarts detected during the current boot |
| `.wae_guard.log` | bootloop guard events |
| `.wae_safe` | safe-mode marker: module stays inert |
| `disable` | manager flag: module is not loaded |

Recovery: reflash the module ZIP, or delete `disable`, `.wae_safe`, `.wae_boot_count`, `.wae_framework_restarts` and `.wae_guard.log` from `/data/adb/modules/com.wmods.wppenhacer/` and reboot.

## Diagnostics

- Tap the module's **Action** button in KernelSU/FinaSU/APatch/Magisk to print the module state, boot guard log and recent WaEnhancer logs.
- Run `su -c sh /data/adb/modules/com.wmods.wppenhacer/report.sh` to create a shareable diagnostic report in `/data/local/tmp/WaEnhancer-report-*.txt`. Pull it with `adb pull <path>` and review it before sharing.
- Module logs use the `WaEnhancer` logcat tag and are also streamed by `service.sh` into `/data/adb/modules/com.wmods.wppenhacer/wae.log` (with `wae.old.log` rotation for the previous boot) so they survive small logcat buffers.

## Building from source

Requirements: JDK 21, the Android SDK with platform 37 and NDK 28.2.13676358, and Git with the native submodules initialized.

```bash
git clone --recursive https://github.com/BhargavPalan/WaEnhancerZygisk.git
cd WaEnhancerZygisk
./gradlew :app:packageZygiskModule :app:testWhatsappDebugUnitTest
```

Set `ANDROID_HOME` or create `local.properties` with `sdk.dir=/path/to/android-sdk` if Gradle cannot find the SDK. Release builds require signing: set `androidStoreFile`, `androidStorePassword`, `androidKeyAlias` and `androidKeyPassword` in `gradle.properties` or as `ORG_GRADLE_PROJECT_*` environment variables. Release builds fail when signing is missing and never fall back to the debug key. The release workflows also require the `KEY_STORE`, `KEY_STORE_PASSWORD`, `ALIAS` and `KEY_PASSWORD` repository secrets.

Build outputs:
* `app/build/outputs/zygisk/` - the three flashable Zygisk ZIP variants.
* `app/build/outputs/apk/whatsapp/release/` and `app/build/outputs/apk/business/release/` - the standalone module APKs.

## Support
If you encounter any issues or have questions about WaEnhancer, please [open an issue](https://github.com/BhargavPalan/WaEnhancerZygisk/issues) or [visit the Telegram community](https://t.me/waenhancer).

## License & Copyright Warning
This project is licensed under the **GNU General Public License v3.0 (GPL-3.0)** - see the [LICENSE](LICENSE) file for details.

**Important Notice for Forks and Derivative Works:**
This is a strong copyleft open-source license. Any derivative works, forks, or software compiled together with this codebase (including via Git submodules) **must** also be open-source and distributed under the exact same GPL-3.0 license terms. Attempting to use this code to create proprietary, closed-source, or commercialized modifications without releasing the full source code is a direct violation of copyright and the GPL-3.0 terms.

## Credits

WaEnhancer Zygisk is based on the original [WaEnhancer](https://github.com/Waenhancer-Dev/WaEnhancer) project, created by [Dev4Mod](https://github.com/Dev4Mod) and its contributors, adapted into a standalone Zygisk module.

Additional projects used by WaEnhancer:
* Bootloader Spoofer - [chiteroman](https://github.com/chiteroman)
* LSPosed Framework Core Patch - [LSPosed](https://github.com/LSPosed)
* Bridge Client and Server - [rhunk](https://github.com/rhunk/)

---

**Note**: Please use WaEnhancer responsibly and in compliance with the terms and conditions of the apps you are modifying. Misuse of this tool may lead to legal consequences.

## Star History

<a href="https://www.star-history.com/?repos=BhargavPalan%2FWaEnhancerZygisk&type=date&legend=top-left">
 <picture>
   <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/chart?repos=BhargavPalan/WaEnhancerZygisk&type=date&theme=dark&legend=top-left" />
   <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/chart?repos=BhargavPalan/WaEnhancerZygisk&type=date&legend=top-left" />
   <img alt="Star History Chart" src="https://api.star-history.com/chart?repos=BhargavPalan/WaEnhancerZygisk&type=date&legend=top-left" />
 </picture>
</a>
