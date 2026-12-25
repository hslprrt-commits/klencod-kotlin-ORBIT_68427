# ORBIT

ORBIT is an Android-first community platform prototype using Kotlin, Jetpack Compose, and local SQLite.

## Included
- Registration and login with PBKDF2 password hashing.
- Display name and unique `@username`.
- Profile editor in Settings for display name, username, and bio.
- Saved bio displayed on the profile screen.
- Profile timeline showing only the signed-in user’s posts.
- Text/news posts and image attachments, copied into app-private storage and shown in the feed/profile.
- Account settings and logout are kept inside the Settings screen, not on the profile timeline.
- Settings for privacy and notification preferences.
- Starter communities with member totals calculated from actual local membership rows.
- Join community action.
- Search local users, send/accept friend requests, view friends, and direct message accepted friends.
- Dark UI with electric-blue accent and vector launcher artwork.

## Build
Open the `ORBIT` folder in Android Studio with Android SDK installed, allow Gradle sync, then build the app from the Build menu. This archive does not include a Gradle wrapper JAR or a prebuilt APK.

## Local prototype limitations
All accounts and social data live in the app's local SQLite database. They are not shared between devices. Real social networking requires a backend, API authorization, server-side privacy enforcement, and push notification infrastructure. Settings currently save local preferences only. Posts and image attachments remain local to this device. No APK build or runtime test is claimed for this source package.
