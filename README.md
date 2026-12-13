---
title: "Tamam: how to run the project"
subtitle: "CS 526 Mobile Application Programming. Team_Hassan Alkhlief"
---

# 1. What is in the zip

| Item | What it is |
|---|---|
| `Tamam/` | The complete Android Studio project (Java). Open this folder in Android Studio. |
| `Tamam/release/tamam-v1.0.apk` | A ready-to-install APK, so the app can be tried without building. |
| `README` (this file) | How to run, test and demonstrate the app. |

Language: Java 11. Minimum Android version: 8.0 (API 26). Compile and target SDK: 37.
External libraries: AppCompat, Material, ConstraintLayout, RecyclerView, Fragment, Lifecycle, osmdroid (maps), Google Play services location. Gradle downloads them automatically.

# 2. Quickest way: install the APK

1. Copy `Tamam/release/tamam-v1.0.apk` to an Android phone (or drag it onto a running emulator).
2. Open the file on the phone. If asked, allow "Install unknown apps" for the app you used to open it.
3. Open **Tamam**. The setup wizard starts (see section 5).

# 3. Run the project from source in Android Studio

1. Install the **latest stable Android Studio**. The project uses Android Gradle Plugin 9.5.3, so an old Android Studio will say the plugin version is not supported. If that happens, use **Help > Check for Updates**.
2. Unzip the file and choose **File > Open**, then select the `Tamam` folder (the one that contains `settings.gradle.kts`).
3. Wait for **Gradle sync** to finish. It needs an internet connection the first time. If asked to install the Android SDK platform 37, click **Install**.
4. Choose a device at the top: a physical phone with USB debugging on, or an emulator (**Device Manager > Create device**, any phone with Android 8.0 or newer).
5. Press the green **Run** button. The app installs and starts.

To make an APK yourself: **Build > Build Bundle(s) / APK(s) > Build APK(s)** with the **debug** build variant. The file is `app/build/outputs/apk/debug/app-debug.apk`.

# 4. Run the automated tests

- Unit tests (59, run on the computer): right-click `app/src/test/java` and choose **Run Tests**, or run `./gradlew test`.
- Instrumented tests (35, need an emulator or phone): right-click `app/src/androidTest/java` and choose **Run Tests**, or run `./gradlew connectedAndroidTest`.
- Run the instrumented tests on an **emulator**. They erase the app's data, and on a phone with the SMS permission they could send real messages.

# 5. First start: the setup wizard

The app asks for these steps. Fill them with test data.

1. **Welcome.** Press Next.
2. **Profile.** Enter a name (required) and optionally a phone number and notes.
3. **Contacts.** Add at least one family contact (name and phone number). On an emulator use the number `5556`. On a phone use a number you control. A real SMS can cost money.
4. **Check-in time.** Choose the daily reminder time and how long the deadline is (12-hour clock).
5. **Medicines** (optional). Add a medicine with a name, one or more times and week days.
6. **Permissions.** Allow notifications, SMS, location and exact alarms. The app still opens if you refuse, and tells you what will not work.
7. **Family PIN.** Choose a PIN. Family members enter it to open Settings or change medicines.
8. **Ready.** Press Start. The app opens on the Home tab.

# 6. How to see every feature quickly (presentation mode)

Most features depend on time, so the app has a **Presentation tools** section at the bottom of **Settings**.

1. Open **Settings**, enter the family PIN, and tap the **version text at the very bottom 5 times**. Demo mode turns on. (In a debug build the tools are always visible.)
2. Use the buttons in **Presentation tools**:

| Button | What you will see |
|---|---|
| Simulate a fall | The "Are you OK?" countdown (30 seconds). Do nothing and the family gets an SMS with the location. Tap "I'm OK" to cancel. |
| Simulate a missed check-in | Today is marked missed and the family is told by SMS. Then tap I'm OK on Home to see the late check-in update. |
| Show the check-in reminder now | The daily reminder notification, spoken aloud if "Read reminders aloud" is on. |
| Show a medicine reminder now | A notification with Taken and Snooze buttons (needs one medicine). The same dose appears in the Medicines tab with an I took it button. |
| Simulate a missed medicine | The missed-dose notification and a Missed entry in History. |
| Simulate a low-battery alert | The low-battery SMS to the family. |
| Load 30 days of demo data | Fills History with a month of check-ins and doses. |
| Restart today's check-in | Resets today so the check-in demo can be repeated (demo mode only). |

3. Look at the **History** tab to see the results, and **Home** for the status card.

Other things to try:

- **Emergency** button on Home: a 5-second countdown, then an SMS with the location and a call to the primary contact. Cancel to stop it.
- **Where am I?** on Home: a map with your position and a button to find the nearest hospital.
- **Settings > Language**: switch between English and Arabic (the layout turns right-to-left).
- **Settings > Backup**: create and share a backup file, then restore it.
- **Medicines**: tap a time in the medicine form to change it, and tap I took it on a waiting dose.

# 7. Notes

- SMS: every alert is a real SMS sent from the phone. On an emulator it goes to another emulator or is ignored. If the SMS permission is refused, the app records the alert as failed and shows a notification instead of sending.
- The app works without internet. Only the map tiles need a connection.
- Fall detection uses the accelerometer and was only tried briefly on a real phone (Low sensitivity). It is best effort and not a medical device.

