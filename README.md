# Drift 0.6

An Android home screen with wallpaper playlists, an optional system wallpaper service, and local app categorization. Android 9 or later.

## Install or update

Install the signed APK over the previous Drift preview to retain existing settings. Open Drift from your current launcher to try it. To make it your default, use **Home studio → Settings → Default home**. You can return to your old launcher in Android Settings → Apps → Default apps → Home app.

### Home

- Swipe up for apps. Reverse the drag to return. Double tap blank space to change wallpaper. Hold the workspace name to undo the last change.
- Tap **Search** on Home to bring up a separate search sheet. Search accepts partial app names, initials, categories, commands and saved scans. After two characters, the best matching app may offer Android shortcuts. Enter opens the top match or executes the command. Use the grip to dismiss. The drawer has its own search field.
- Swipe right across open wallpaper for **Widgets**. You can also swipe left from the right half of the wallpaper. Reverse that gesture, tap Home or press Back to return. The page brings together widgets, local suggestions, a note shortcut, battery and the next alarm.
- Tap the sliders at the bottom right or hold open space to open **Home studio**. Hold Search to open the local scratchpad. It saves on dismissal. Copy is explicit.
- **Layout → Dock** opens a visual picker for up to five apps. Drag a dock icon sideways to reorder. Open **Layout → Folders** or hold a dock icon and select **Folder**. Choose several apps, include an automatic category, or combine the two. Folder options include a name and three or four columns. Recent sorting is available with learning enabled. A short line marks a cover. Swipe up on it to open the folder, tap it to launch the original app.
- **Layout → Widgets** shows all widgets. Add one and approve Android's binding prompt. Tap its name to select it. Use the controls beside a widget to move it first, change its height, or remove it. The available height depends on the screen. Tap the widget counter to cycle. Hold it for management.
- **Settings → Gestures** lets you change the double tap action, disable horizontal glide, and reduce motion.

### Smart stack

Playback, the selected widget, nearby alarms and optional calendar events share space above the dock. Tap the dots to move between them. Your selection has priority for two minutes. The wallpaper darkens locally for legibility. Widget providers control their own backgrounds.

App suggestions have their own horizontal strip. Swipe along it to browse, tap an app to open it or hold for an explanation and controls. The strip omits dock apps and hides when there is too little room. Turn it off in **Home studio → Stack → Home suggestions**. Use Search or Widgets for more room.

Open **Home studio → Stack** to choose context cards. **Next event** asks for calendar read permission. While Home is active, Drift can show a timed event in the next hour. Its title and time stay in memory. The event moves ahead of media in the last ten minutes. Turn it off in Stack or revoke the permission in Android settings.

Open **Settings → Learning** to opt into on-device suggestions. Drift uses launches from this launcher, time of day, weekday, workspace, headphones and app sequences. Repeated use of the scratchpad can suggest Notes without looking at what you wrote. Headphones and workspace can suggest relevant categories even with learning off. Pause learning or clear launch counts here.

- **Light and movement** optionally samples the light sensor and accelerometer for about 1.5 seconds when Home becomes active. Only counts by coarse conditions such as dim or moving contribute to the saved history. The signal describes phone movement and can be wrong.
- **Recent notifications** optionally promotes apps with an active alert from the past hour. Requires Android notification access. No alert text or history is stored for ranking. You can revoke access in Android settings.

### App actions and playback

Hold an icon for a compact card tinted from the app or wallpaper. Drift shows up to three Android shortcuts when it has shortcut host access and the app offers them. This works with any participating app. It does not read a Notion account or workspace. **Home studio → Style → Themed app icons** uses each app’s own monochrome layer on Android 13 and later. Other apps retain their artwork with an optional glass rim. **Style → Wallpaper glow** follows the photo. **App glow** samples the original icon and falls back to the wallpaper if no strong color is available. An adjustable control accent is separate from the icon tint.

For playback and up to two recent notification previews on an app card, open **Home studio → Settings → Media**. Android requires notification access, which allows Drift to read device notifications. Grant it only if you want these features. Each can be hidden separately. Revoke access in Android settings. Some devices restrict this permission for sideloaded apps. Controls depend on the active Android media session. Hold the track name to open the player and scrub when the session supports seeking.

### App drawer

**A–Z** opens by default. While dragging, apps matching the initial under your finger stay bright and other icons dim. Start sideways over an app to glide, then lift to launch. A vertical scroll never commits a choice. Hold an app until its menu opens, slide to an action and lift to select. Lift without sliding to leave the menu open. Drag the right edge to jump between sections. All icons return to full brightness when scrolling stops. The grid button switches between four and five columns. Icons are prepared on a worker thread and reused while scrolling. Large installations can take a moment to load initially.

**Jump** replaces Pinned. Slide across the keys to preview matching apps and lift to jump to the letter. The invisible alphabet strip now occupies the lower part of the right edge. A flick coasts through the list. Move the strip under **Settings → Gestures → Left-hand alphabet**. Hold an app and choose **Dock** to place it on Home. Old favorites are no longer shown.

Swipe horizontally across the drawer header or bottom bar to change sections. Swipe vertically in either direction on the bottom bar to close, even deep in a list. Short flicks carry momentum. Slow movements can reverse before release. The edge of the opening drawer follows your touch and a sampled outline of the current photo.

**Categories** groups apps locally using labels, package names and Android metadata. Open a group to view its apps. Press Back or tap its heading to return. Hold an icon and choose **Change category** to correct the result or restore automatic classification. Search covers all groups.

**Search** also handles arithmetic, common length, mass and time conversions, and actions. Try `(8+7)*3`, `5 ft in cm`, `15 min`, `wifi`, `bluetooth`, `scratchpad`, `wallpaper`, `alarm` or a workspace name. The timer action requests Android's clock app using SET_ALARM. Availability depends on your installed apps.

### Wallpaper and clock

1. Open **Home studio → Wallpaper** and choose **Add photos** or **Watch folder**. They share the active queue. Your first pictures replace the sample landscapes.
2. Tap the picture in Home studio to see the thumbnail grid. **Save** takes a named snapshot of the photo selection, watched folder, exclusions and current photo. **Playlists** restores a snapshot. Save changes before switching. Removing entries never deletes the original pictures.
3. **Rotation** controls the interval and shuffle. Rotation is paused initially. Shuffle defaults to on unless a preference was already saved. Double tap open space for the next photo or tap the shuffle icon in Home studio for a single shuffled pick. The shuffle cycle survives a restart. Drift checks every 30 seconds while visible and on resume. Android may defer background checks. Only the selected directory's top level is scanned.
4. Hold the clock and choose **Subtle**, **Balanced** or **Expressive**. The choice applies across photos. Expressive can separate the hour and minute around a centered subject or stack them beside it. Use **Auto** for this behavior. Per-photo edits take precedence. Pinch the clock to resize. Hold it to choose a shape, face, color, alignment and height for this picture. Auto scores candidate positions against the current photo, measuring busy edges, brightness changes and subject overlap. The Fluid face derives weight and spacing from local detail. Adjust these under Type, or change the hue under Color. The wallpaper and cached foreground move separately into the drawer. **Reset photo** clears the design for that picture. Under **Clock**, automatic ML Kit subject segmentation runs locally for personal photos. Google Play services may need to download the model on first use. Use **ML Kit** to retry or replace a previously saved manual mask. Use **Refine** to paint and erase corrections. Segmentation estimates foreground membership. It does not measure distance. It can miss fine edges or fail on a landscape. The built-in scenes have a separate skyline option.
5. **Settings → Sync system colors** opens the Android wallpaper preview. Confirm only if you want to replace the system wallpaper on the selected screens. Android controls the final system palette. Choose another system wallpaper to stop syncing. Pause rotation separately.
6. When a subject mask is ready, Drift can move the foreground separately during wallpaper changes, unlock and drawer gestures. Use **Style → Reduced motion** to reduce these effects. Drift animates its own Home window when it regains focus after unlock. Android and the device manufacturer control the lock screen, Overview and system app transitions.

### On-device tools

Enable **Home studio → On device → ML Kit tools** for optional, user-triggered tasks. These tools are separate from automatic wallpaper depth.

- **Scan image** uses Latin-script OCR on one file you choose. Copy text or explicitly save it to launcher search. Saved scans are limited to 12 texts of up to 12,000 characters. Clear them in On device. Turning the tools off hides saved scans without deleting them.
- **Actions** in Notes or a scan looks for phone numbers, addresses, dates, web links and email using the English entity model. It opens the relevant Android app for review.
- **Replies** uses an English message from Notes or an eligible messaging notification. Selecting a suggestion copies it to the clipboard. Drift never sends the message.

Each request closes its model client when the task finishes. The SDK and Play services control model downloads and caches. First use can take time or need a retry. There is no background gallery or clipboard indexing.

### Workspaces and privacy

Tap the workspace name to switch between Everyday, Focus and Night. Each starts from your current setup. Dock, grid density, playlist, rotation, clock visibility and atmosphere strength can then differ. The daily schedule applies on the next check. Manual switching pauses it. Workspaces are launcher layouts, not Android user profiles.

ML Kit and its dependencies add network, network state, wake lock and foreground service permissions. Model delivery and SDK diagnostics may use the network. Drift passes the wallpaper to the on-device segmenter and has no photo upload service. The notification listener saves no notification history. Drift stores references to selected images, local masks, settings and the scratchpad. A cloud file provider may fetch photos on your behalf. Removing a folder from rotation does not revoke persisted grants. Clear app storage to reset the library and grants. **Settings → Learning** enables optional local launch counts by time of day. Clear counts or pause learning there.

## Roadmap status in 0.6

| Phase | Available | Still open |
| --- | --- | --- |
| Foundation | Home role, cached app inventory, dock, drawer and saved settings | Free placement on a home grid |
| Interactions | Velocity-sensitive swipes, one-handed Jump, pinch, shortcut glide, dock reorder and haptics | Dragging between surfaces and full gesture remapping |
| Visuals | Wallpaper palettes, atmosphere, glass surfaces and per-photo depth clocks | Broader photo validation and better fine-edge handling |
| Productivity | Widget page and stack, independent Home search, cover folders, shortcuts, conversions and notes | More search providers, expanded folders and horizontal widget sizing |
| Personalization | Clock editor, themed app icons, four or five columns, motion and accent controls | Icon packs, complete presets and backup |
| Context | Scheduled workspaces, prioritized cards, media, headphones, calendar, alarms and notification previews | Arbitrary automation rules |
| Learning | Time, weekday, sequence, workspace and optional environmental signals | Longer routine patterns |
| Optional ML | Subject segmentation, OCR, entity extraction and smart replies | Broader language support and device-specific generative features |
| Refinement | Automated checks on simulated Android layouts | Realme frame timings, accessibility audit, battery and player compatibility |

## Build and test

Use JDK 17, SDK platform 35 and the Gradle 8.9 wrapper. Set ANDROID_HOME or open the project in Android Studio. Run `./gradlew :app:assembleDebug :app:testDebugUnitTest`. The preview APK was built with Gradle and signed with a local development certificate. The signing key is not in this repository. An independently signed build needs a separate installation.

JUnit and Robolectric tests exercise the drawer, simulated phone layouts, recycled icons, category corrections, workspace transitions, rotation, saved playlists, search commands and depth masks. Device-specific integration, real widget providers, frame pacing and Realme UI color behavior require physical testing.

The public EvanSunde/NOSAtmosphereEffect project informed the workflow. Drift uses its own renderer and playlist implementation.
