# RomBackup 📱💾

**RomBackup** is a powerful, modern Android application built entirely with Jetpack Compose. It allows rooted users to instantly extract their ROM information, backup and restore system settings, manage autostart behavior, and generate extensive comparisons between different app states (e.g., across ROM flashes).

Built with a stunning, edge-to-edge Glassmorphism UI that supports full user customization including custom gallery background images and a 30-color theming palette!

---

## 🌟 Key Features

*   **System & ROM Analyzer:** Bypasses standard Android constraints using root (`su`) to gather deep OS-level properties (like `ro.crdroid.version`, `uname -a`, etc.) directly from the kernel.
*   **Modular Zip Backup/Restore:** 
    *   Package Global Settings, Secure Settings, System Settings, and UI Preferences directly into a neat `.zip` file.
    *   Saves a comprehensive text-based list of all User and System Apps inside the archive.
*   **Cross-ROM App Comparison Engine:** Restore a `.zip` backup and use the built-in diff engine to instantly see:
    *   **New Apps** (Installed since the backup)
    *   **Missing Apps** (Wiped or lost during a ROM flash)
    *   **Updated Apps** (Version jumps)
*   **Root Autostart Manager:** Deeply scans Android's `BOOT_COMPLETED` broadcast receivers via `PackageManager`. Toggle them on/off instantly via root shell `pm disable` to save battery!
*   **Fully Searchable & Sortable:** Advanced filtering and sorting mechanics built into the App Manager and Autostart Manager (Sort by A-Z, Date Installed, Enabled/Disabled states).
*   **Performance Optimized:** Specifically tuned to run butter-smooth even on older devices (like the Redmi Note 5 Pro) by heavily optimizing Bitmap rendering and using Compose State hoisting.
*   **Ultimate UI Customization:**
    *   Import any image from your gallery to set as the persistent app background.
    *   Universal Translucency: Adjust UI card transparency and background image dimming on the fly.
    *   Pick between **30 distinct Theme colors**, and individually customize your Primary and Secondary text colors to perfectly compliment your background!

## 🚀 Technical Highlights

- **UI Framework:** 100% Jetpack Compose using Material 3 guidelines.
- **Root Interactions:** Employs heavily optimized, non-blocking `Dispatchers.IO` coroutines to execute root commands without stalling the main UI thread.
- **State Management:** Reactive local state persistence using Kotlin coroutines and Android `SharedPreferences`.

## 🛠️ Installation

1. Download the latest `app-debug.apk` from the Releases section (or build from source).
2. Install the APK on your rooted Android device.
3. Grant **Superuser (Root)** permissions when prompted on launch.

## 💻 Build from Source

Requirements:
- Android Studio Iguana (or newer)
- JDK 17+

```bash
git clone https://github.com/YOUR_USERNAME/RomBackup.git
cd RomBackup
./gradlew assembleDebug
```

## ⚠️ Disclaimer

Modifying System Settings, UI Preferences, and disabling Boot Receivers via Root can cause bootloops or application crashes if used improperly. Ensure you take a full custom recovery (TWRP) backup before modifying critical system values.

---
*Created by an AI Assistant in collaboration with the user.*
