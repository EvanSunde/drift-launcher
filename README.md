# Drift 0.2 • Android launcher preview

Drift runs on Android 9 and later. This preview contains an original launcher and an optional live wallpaper service in the same APK. It uses Android framework APIs and has no network permission. A cloud file provider you select can still fetch photos on your behalf.

## Try it safely

1. Install the test APK and open Drift from your existing launcher. No default changes are required.
2. Double tap blank space between the clock and dock to change the landscape. Hold the playlist chip to undo, or tap it to open Home studio.
3. Choose **Photos** for a multi-selection or **Folder** for one directory. They share a single queue. The first personal images replace the three samples. Tap the playlist thumbnail to manage it. File names come from Android document identifiers and may be numeric.
4. Choose **Rotation**. Rotation starts paused. The home screen checks every 30 seconds and on resume. Android can delay scheduled background work, which runs at most about every 15 minutes. Short intervals work best with Drift visible. Only the top level of the folder is scanned. Removing a photo from rotation never deletes the original.
5. To apply the same wallpaper outside Drift, choose **Settings → Sync system colors** and confirm the Android wallpaper preview. This replaces the wallpaper on the selected screens. Back up a unique existing wallpaper before replacing it. Android controls the resulting system palette. Drift can run without this step.
6. Swipe up from the landscape or tap **Search apps**. Hold an app to pin it, see app info or open supported shortcuts once Drift is the default launcher. Drag the drawer heading down or press Back to close. Up to five dock pins are supported.
7. Choose **Settings → Choose default home app** only when you want to use Drift every day. Return to your previous home app through Android Settings → Apps → Default apps → Home app. Select another system wallpaper separately to turn off the wallpaper service. Pause rotation before switching away.

## New in 0.2

- Drag up from the home screen or pull down at the top of the app list. Release velocity influences the destination. Touch the moving drawer to take control again.
- In **All apps**, drag the right edge to jump between letters. The grid button switches between four and five columns. Select **Pinned** for your dock apps. App icons are prepared on a worker thread before the list is displayed. A large app collection may take a moment to appear at first launch.
- Hold a dock icon and select **Folder → Edit folder**. The white line beneath a cover indicates that swiping up opens a folder. A tap still launches the cover app. Hold an unpinned app and select **Folder** to assign it to an existing pin.
- Open **Home studio → Widgets → Add**. Approve Android’s binding prompt and complete any widget setup. Tap the stack counter to cycle and hold it for resize and removal. Widget sizes are shared across the stack. Wide, short widgets fit best.
- Under **Clock**, try landscape depth on a mountain or skyline. Reopen **Clock** to adjust its vertical alignment. The setting is saved for that image. The algorithm follows one continuous contrast edge and limits digit overlap. Complex portraits and indoor scenes can give poor results.
- The v0.2 preview retains the v0.1 application ID and development certificate. Install as an update to keep preferences.

## Privacy and scope

The system picker grants access to the photos and folder you choose. Drift stores URI references. Excluding a photo or stopping folder scans does not revoke old persisted grants. Clear app storage to reset the library, preferences and saved grants. Choose local files for reliable offline access.

**Settings → Search preferences** is opt-in. Launch counts in four six-hour periods break ties among text matches. You can pause learning or erase counts. There is no usage access, notification access, analytics SDK, subscription or cloud AI.

This is an early test build. Full subject masking, multiple named playlists, work profiles and profile automation are future work. One failed decode can show a fallback landscape until you skip the file. The app does not guarantee frame rate or exact background timing.

## Build and test

Use JDK 17, Android SDK platform 35 and Gradle 8.9. Set ANDROID_HOME or open this directory in Android Studio. Run ./gradlew :app:assembleDebug :app:testDebugUnitTest. The supplied test APK was compiled directly with the Android SDK tools and signed with a local development key. A locally rebuilt APK signed with another key requires uninstalling this preview first. Keep your original photos. No signing key is included.

The queue tests cover wrap, timing, single images and shuffle cycles. Robolectric tests cover startup, simulated folder changes, wallpaper switching, reversing a change, rendering, menu creation, swipe dispatch, skyline detection and cell recycling with 120 simulated apps. Test the real picker, OEM wallpaper preview, system palette, background scheduling and launcher switching on your phone before relying on it.

The public EvanSunde/NOSAtmosphereEffect project informed the wallpaper workflow. Drift implements its own rendering, playlist and Android wallpaper integration.
