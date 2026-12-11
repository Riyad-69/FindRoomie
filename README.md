# FindRoomie

FindRoomie is a small Android app for listing and discovering rooms, then starting a
one-to-one conversation between the person looking for a room and the person listing it.

The repository root also contains a prebuilt debug APK. The maintained source lives in
`app/`; the APK may be older than the source.

## Features

- Email/password accounts with two roles: **client** (looking for a room) and **provider**
  (listing a room).
- Client discovery screen with case-insensitive location search and a maximum-rent filter.
- Provider listing editor with validation for rent, location, and preferences.
- Room detail screen showing the provider's public display name, rent, location, and
  preferences.
- One-to-one chat with a participant-scoped conversation list, message history, timestamps,
  and a last-message preview.
- Password reset by email.
- Light and dark Material 3 themes.

## Stack

- Kotlin, Android SDK (compile/target 36, min 23)
- AndroidX AppCompat, Material 3, RecyclerView, ConstraintLayout
- Firebase Authentication (email/password)
- Cloud Firestore
- Gradle 8.13, Android Gradle Plugin 8.13.2, Kotlin 2.0.21
- JUnit 4 for JVM unit tests

## Project structure

```
app/src/main/java/com/cse489/findroomie/
  LoginActivity.kt            sign-in, auto-login, password reset
  SignupActivity.kt           account + profile creation
  ClientDashboardActivity.kt  room discovery and filtering
  ProviderDashboardActivity.kt listing status and actions
  AddEditRoomActivity.kt      create/update a listing
  RoomDetailActivity.kt       listing details + chat entry point
  ChatsActivity.kt            conversation list for either role
  ChatActivity.kt             one-to-one message thread
  Validation.kt               pure validation/filter rules
  ChatIds.kt                  stable conversation-id helpers
  Profiles.kt                 public-profile backfill/name lookup
  AuthMessages.kt             safe Firebase auth error messages
app/src/test/java/...         JVM unit tests for pure logic
firestore.rules               server-side authorization
firebase.json                 rules deployment config
```

## Data model

| Collection | Document id | Fields | Access |
| --- | --- | --- | --- |
| `users` | Firebase UID | `uid`, `name`, `email`, `role`, `createdAt` | Owner only |
| `public_profiles` | Firebase UID | `uid`, `name`, `role` | Read by signed-in users |
| `rooms` | provider UID | `rent`, `location`, `preferences`, `providerId`, `updatedAt` | Read by signed-in users; write by owner |
| `chats` | sorted `uidA_uidB` | `participants`, `lastMessage`, `lastMessageAt`, `lastSenderId` | Participants only |
| `chats/{id}/messages` | auto id | `senderId`, `text`, `timestamp` | Participants only; immutable |

Splitting `users` and `public_profiles` keeps email addresses private while still letting
clients see a provider's display name. Existing accounts are backfilled the next time they
sign in; until then other users see a generic display name.

## Setup

1. Install **JDK 17** or newer and Android Studio. The Android SDK is required.
2. Create a Firebase project and add an Android app with package name
   `com.cse489.findroomie`.
3. In Firebase, enable **Authentication → Sign-in method → Email/Password**.
4. Create a **Cloud Firestore** database.
5. Download your `google-services.json` and place it at `app/google-services.json`.
   A placeholder shape is provided in `app/google-services.json.example`. Neither the real
   file nor signing keys should be committed.
6. Deploy the security rules, either from the Firebase console (paste `firestore.rules`) or
   with the Firebase CLI:
   ```sh
   firebase deploy --only firestore:rules
   ```
7. Build and install:
   ```sh
   ./gradlew assembleDebug
   ```
   Or open the project in Android Studio and run the `app` configuration.

`local.properties` (the SDK path) is generated locally and is intentionally git-ignored.

## Tests

The pure game rules are covered by JVM unit tests, independent of Firebase:

```sh
./gradlew testDebugUnitTest
```

Covered behavior: email/name/password validation, rent parsing, location matching,
budget filtering and sorting, preference/message length limits, and stable chat ids.

The tests were added during a portfolio review. That review environment did not have a
JDK 17 installation, so the Gradle build and tests could not be executed there; run the
commands above before relying on them.

## Security notes

- Firestore rules are deny-by-default and enforce ownership on rooms, profiles, chats, and
  messages.
- Room documents can only be written by the provider whose UID matches the document id, and
  the `providerId` field must match too.
- Chat documents and messages are restricted to their two participants. Messages are
  immutable once written.
- Email addresses live only in the owner-only `users` document.
- Android cloud backup is disabled so cached data is not copied off-device.
- Firebase Authentication handles password hashing; this app never stores passwords.

## Known limitations

- One room per provider: the room document id is the provider UID.
- Location filtering happens in memory after loading the room list. That is fine for a small
  catalog but would need pagination/indexes at scale.
- Chat uses client-generated timestamps, a simple last-message preview, and no read
  receipts, typing indicators, attachments, or push notifications.
- No image uploads for listings or profiles.
- Existing users must sign in once after the `public_profiles` change to appear with their
  name to other users.
- No instrumentation/UI test suite is included.

## License

No license file is present in this repository. Do not redistribute the code without the
author's permission.
