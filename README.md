# Tasty Home Madina Kitchen – Order Manager

Android Studio source project (English + Sinhala, LKR).

## Features
- Add orders received by Call or WhatsApp
- Customer name and optional phone number
- Food items, food total, delivery fee, and optional business cost
- Status: Pending, Preparing, Ready, Completed
- Today's order count, completed sales, and estimated profit
- Daily report sharing and bill sharing using Android's Share sheet
- Local on-device storage using SharedPreferences
- JSON backup sharing

## Build an APK
1. Install Android Studio on a computer.
2. Open this project folder in Android Studio.
3. Allow Gradle sync and install Android SDK Platform 35 if prompted.
4. Choose Build > Build Bundle(s) / APK(s) > Build APK(s).
5. The debug APK is normally created at `app/build/outputs/apk/debug/app-debug.apk`.

## Important
- This is a starter app project, not a precompiled APK.
- Data is stored on this phone only. Export a JSON backup regularly.
- Profit is an estimate: enter food/packaging cost for each order. It does not automatically know ingredient or overhead costs.
- The backup feature shares JSON text; it does not currently restore/import a backup.

## Build an APK using only an Android phone (GitHub Actions)
1. In Chrome, sign in to GitHub and create a new repository.
2. Upload all project files and folders from this ZIP (including the hidden `.github` folder).
3. Open the repository's **Actions** tab, select **Build Tasty Home Madina APK**, and tap **Run workflow**.
4. When the run finishes successfully, open the run and download the **TastyHomeMadina-debug-apk** artifact.
5. Extract the downloaded artifact ZIP and tap `app-debug.apk` to install. Android may ask you to allow installs from Chrome/Files.
