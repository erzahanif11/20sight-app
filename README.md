<p align="center">
  <img src="app/src/main/ic_launcher-playstore.png" width="80" height="80" alt="20Sight Logo" />
</p>

<h1 align="center">20Sight</h1>
<h2 align="center">Eye Care & Screen Time Companion</h2>

<p align="center">
  <b>Give your eyes room to breathe with the 20-20-20 rule.</b>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Platform-Android-green?style=flat-square&logo=android" alt="Platform"/>
  <img src="https://img.shields.io/badge/Language-Kotlin-purple?style=flat-square&logo=kotlin" alt="Language"/>
  <img src="https://img.shields.io/badge/UI-Jetpack%20Compose-blue?style=flat-square&logo=jetpackcompose" alt="UI"/>
</p>

---

## 📌 About 20Sight

**20Sight** is a modern Android application designed to combat digital eye strain (*asthenopia*) caused by prolonged screen exposure. It puts the scientifically backed **20-20-20 rule** into practice: 

> *Every **20 minutes**, look away at an object **20 feet** (6 meters) away for at least **20 seconds**.*

With background screen-state tracking, full-screen break overlays, and weekly consistency insights, 20Sight helps you build healthy screen habits effortlessly.

---

## ✨ Features

- ⏱️ **Automatic 20-20-20 Timer:** Tracks active screen time seamlessly in the background.
- 🖼️ **System Overlay Break Screen:** Automatically displays a soothing full-screen prompt over any running app when it's time to rest your eyes.
- 🔒 **Strict Mode:** Prevents prematurely dismissing the break screen for maximum discipline.
- 🔋 **Smart Screen State Detection:** Automatically pauses/resets the timer when your device screen turns off to conserve battery and keep stats accurate.
- 📊 **Weekly Statistics & Insights:** Visual bar charts tracking daily break achievements, streak counts, and total rest minutes.
- ⚙️ **Custom Work & Break Intervals:** Tailor screen focus time (minutes) and rest time (seconds) to fit your personal workflow.
- 🌐 **Multi-Language Support:** Full localization for **English** 🇺🇸 and **Indonesian** 🇮🇩.
- 🎨 **Material 3 & Dark Theme:** Built with Jetpack Compose featuring dynamic Light, Dark, and System theme switching.

---

## 📥 Download & Installation

Get the latest APK from the **[Releases](../../releases/latest)** section.

1. Download the latest `20Sight-v1.0.0.apk`.
2. Install the APK on your Android device (Android 8.0+ / API 26+ required).
3. Open the app and grant **Notification** and **Display over other apps (Overlay)** permissions during onboarding.
4. Tap **Start** to begin protecting your eyes!

---

## 🛠️ Tech Stack & Architecture

- **Language:** Kotlin (100%)
- **UI Framework:** Jetpack Compose + Material 3
- **Navigation:** Jetpack Navigation Compose
- **State Management:** Kotlin StateFlow & Coroutines
- **Background Service:** Android Foreground Service with System Alert Window (`TYPE_APPLICATION_OVERLAY`)
- **Storage:** Shared Preferences / Custom AppPreferences

---

## 🚀 Building from Source

To clone and build the project locally:

```bash
# Clone the repository
git clone https://github.com/YOUR_USERNAME/20Sight_Project.git

# Navigate into project directory
cd 20Sight_Project

# Build Debug APK
./gradlew assembleDebug
```

Open the project in **Android Studio** and click **Run**.

---

## 📄 License

Distributed under the MIT License. Feel free to use and modify for open-source contributions.
