# ORBIT project status

## Current source scope
- Android application built with Kotlin and Jetpack Compose.
- Local SQLite accounts with PBKDF2 password hashing.
- Registration collects display name, unique username, email, and password.
- Profile editing (display name, username, bio) is inside Settings.
- The profile page displays the saved bio; the editor is not kept on the profile page.
- Community member counts are calculated from `community_members`; no seeded or fabricated member totals are displayed.
- Users can join seeded starter communities; membership counts reflect local database rows.
- Local friend requests, accepting requests, friend list, and friend-only direct messages are implemented.
- Privacy and notification preferences are stored in Android SharedPreferences.

## Important limitations
- This build is a local-device prototype. Accounts, friend requests, community memberships, and messages are stored only in the SQLite database on that device.
- Different devices do not share users, friends, communities, or messages. A shared backend and authenticated API are required for real cross-device social networking.
- Privacy switches are local preferences and are not server-enforced until a backend is added.
- Email notifications, push delivery, password reset, and secure session management are not implemented.
- No APK build or emulator/device test has been run in this environment.

## Database migration
- SQLite schema version 2 adds `display_name`, community membership, friend request, and message tables.
- Existing community member strings are ignored for displayed counts; counts come only from membership rows.
