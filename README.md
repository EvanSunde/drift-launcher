# Drift 0.3

An Android home screen with wallpaper playlists, an optional system wallpaper service, and local app categorization. Android 9 or later.

## Install or update

Install the signed APK over the previous Drift preview to retain existing settings. Open Drift from your current launcher to try it. To make it your default, use **Home studio → Settings → Choose default home app**. You can return to your old launcher in Android Settings → Apps → Default apps → Home app.

### Home

- Swipe up for apps. Reverse the drag to return. Double tap blank space to change wallpaper. Hold the workspace name to undo the last change.
- Tap the sliders at the bottom right or hold open space to open **Home studio**. Hold Search to open the local scratchpad. It saves on dismissal. Copy is explicit.
- Drag a dock icon sideways to reorder it. Hold one and select **Folder → Edit folder** to group apps under it. A short line marks a cover. Swipe up on it to open the folder. Tap to launch the original app.
- Open **Widgets → Add** to choose a home widget and approve Android's binding prompt. Tap a stack counter to cycle. Hold the counter for resize and removal. All widgets share a height. Short, wide widgets fit best.

### App drawer

**A–Z** opens by default. A letter appears during scrolling and fades after the list settles. Drag the right edge to jump between sections. The grid button switches between four and five columns. Icons are prepared on a worker thread and reused while scrolling. Large installations can take a moment to load initially.

**Pinned** holds favorites independently from the five-slot dock. At first it mirrors your existing dock. Hold an app and choose **Pin** for the drawer or **Dock** for Home. A full dock lets you choose which entry to replace.

**Categories** groups apps locally using labels, package names and Android metadata. Open a group to view its apps. Press Back or tap its heading to return. Hold an icon and choose **Change category** to correct the result or restore automatic classification. Search covers all groups.

**Search** also handles arithmetic, common length, mass and time conversions, and actions. Try `(8+7)*3`, `5 ft in cm`, `15 min`, `wifi`, `bluetooth`, `scratchpad`, `wallpaper`, `alarm` or a workspace name. The timer action requests Android's clock app using SET_ALARM. Availability depends on your installed apps.

### Wallpaper and clock

1. Choose **Photos** to add images or **Folder** to follow one directory. They share the active queue. Your first pictures replace the sample landscapes.
2. Tap the picture in Home studio to see the thumbnail grid. **Save** takes a named snapshot of the photo selection, watched folder, exclusions and current photo. **Playlists** restores a snapshot. Save changes before switching. Removing entries never deletes the original pictures.
3. **Rotation** controls the interval and shuffle. Rotation is paused initially. Drift checks every 30 seconds while visible and on resume. Android may defer background checks. Only the selected directory's top level is scanned.
4. Under **Clock**, try landscape depth for a skyline or **Select foreground subject** to seed a selection with a tap. The local color and edge algorithm works best with clear contrast. Use Paint and Erase to correct the mask. Apply, then reopen Clock to adjust its height. Mask boundaries are approximate. **Style** controls accent color and reduced motion.
5. **Settings → Sync system colors** opens the Android wallpaper preview. Confirm only if you want to replace the system wallpaper on the selected screens. Android controls the final system palette. Choose another system wallpaper to stop syncing. Pause rotation separately.

### Workspaces and privacy

Tap the workspace name to switch between Everyday, Focus and Night. Each starts from your current setup. Dock, favorites, grid density, playlist, rotation, clock visibility, weight and atmosphere strength can then differ. The daily schedule applies on the next check. Manual switching pauses it. Workspaces are launcher layouts, not Android user profiles.

Drift has no network permission. It stores references to selected images, local masks, settings and the scratchpad. A cloud file provider may fetch photos on your behalf. Removing a folder from rotation does not revoke persisted grants. Clear app storage to reset the library and grants. **Settings → Search preferences** enables optional local launch counts by time of day. Clear counts or pause learning there.

## Build and test

Use JDK 17, SDK platform 35 and the Gradle 8.9 wrapper. Set ANDROID_HOME or open the project in Android Studio. Run `./gradlew :app:assembleDebug :app:testDebugUnitTest`. The preview APK was compiled directly with Android SDK tools and signed with a local development certificate. The signing key is not in this repository. An independently signed build needs a separate installation.

JUnit and Robolectric tests exercise the drawer, simulated phone layouts, recycled icons, category corrections, workspace transitions, rotation, saved playlists, search commands and depth masks. Device-specific integration, real widget providers, frame pacing and Realme UI color behavior require physical testing.

The public EvanSunde/NOSAtmosphereEffect project informed the workflow. Drift uses its own renderer and playlist implementation.
