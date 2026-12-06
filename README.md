# Campus Study Group Finder

COMP3074 Mobile Application Development I · Group P100 · George Brown College
Kotlin · Jetpack Compose · MVVM · Firebase Authentication · Cloud Firestore · Google Maps SDK

Students find, join and host study sessions for their courses, on campus or online.
Version **1.0** (versionCode 3).

## Team
| Member | Area |
|---|---|
| Munir Howlader | Data layer, discovery (feed, search, date filter), Firebase Auth & session lifecycle, Firestore rules |
| Ben Morrison | Architecture, Maps & location, profile, About, release polish |

## Features
| # | Screen | What it does |
|---|---|---|
| 1 | Splash | Restores a saved Firebase sign-in and routes to Home or Login |
| 2 | Login / Sign Up | Email + password with validation and friendly errors (FR-01, FR-02) |
| 3 | Feed (Home) | Live list of upcoming sessions, search by course or topic, filter by date (FR-05, FR-06, FR-15) |
| 4 | Session Details | Live map preview, join / leave with a seat count, creator-only Edit / Delete, Share (FR-07 to FR-11, FR-17) |
| 5 | Create / Edit Session | One form, two modes; campus and room dropdowns, date/time pickers, validation (FR-03, FR-04, FR-13) |
| 6 | Session Map | Full Google Map, "you are here" dot when location is allowed, Get Directions hand-off (FR-11, FR-12) |
| 7 | My Sessions | Joined and Created tabs |
| 8 | Profile | Signed-in user details, Edit Profile, About, Sign Out |
| 9 | About | App version (read from the build) and team (FR-14) |
| 10 | Edit Profile | Name, program and enrolled course chips, saved to Firestore (FR-16) |

Sessions are cached on the device (Firestore offline persistence), so the feed still shows the last
known sessions with no network (FR-18).

## Set up a clean clone

### 1. Toolchain
- Android Studio (its bundled JDK is fine). The project uses **AGP 9.4.0, Gradle 9.7.1, Kotlin 2.2.10**
  (AGP's built-in Kotlin), compileSdk / targetSdk 35, minSdk 26.
- Gradle 8.x can't run on the Java 25 that ships with current Android Studio, which is why the project is on Gradle 9.
- The Android SDK path goes in `local.properties` (Android Studio writes it on first open):
  `sdk.dir=C\:\\Users\\<you>\\AppData\\Local\\Android\\Sdk`

### 2. Firebase
`app/google-services.json` is committed and points at the team's Firebase project, so Auth and Firestore
work straight after cloning. If you fork this into your own Firebase project:
1. Create a Firebase project, add an Android app with package `ca.georgebrown.studygroupfinder`.
2. Download its `google-services.json` into `app/`.
3. In the console, turn on **Authentication → Email/Password** and create a **Cloud Firestore** database.

### 3. Firestore security rules
The rules live in [`firestore.rules`](firestore.rules): signed-in reads only, only the creator can edit or
delete a session, capacity 2–20, and join / leave can only add or remove your own id. Deploy them one of two ways:
- **Console:** Firestore Database → Rules → paste the file → Publish.
- **CLI:** `npm i -g firebase-tools`, `firebase login`, `firebase init firestore` (keep `firestore.rules`),
  then `firebase deploy --only firestore:rules`.

### 4. Google Maps API key
The key is read from `local.properties`, which is git-ignored, so it never reaches GitHub. Add one line:
```
MAPS_API_KEY=AIza...
```
1. Google Cloud Console → APIs & Services → enable **Maps SDK for Android**.
2. Create an API key and restrict it to **Android apps**: package `ca.georgebrown.studygroupfinder` plus the
   SHA-1 of every keystore you build with. Get the debug SHA-1 with `gradlew signingReport`.
3. Without a key the app still runs: every map shows a drawn placeholder instead of a blank grey map.

### 5. Emulator
Use an emulator with a **Google Play** system image (Google APIs alone lacks Play Services for location).
To test the "you are here" dot, set a location in the emulator's Extended controls → Location
(for example George Brown Casa Loma, 43.6761, -79.4105).

### 6. Build, run, test
```
gradlew assembleDebug          # build the APK (app/build/outputs/apk/debug/)
gradlew testDebugUnitTest      # JVM unit tests
```
Or open the folder in Android Studio and press Run.

## Project layout
```
data/model          User, StudySession (proposal Section 7)
data/repository     AuthRepository     -> FirebaseAuthRepository (LocalAuthRepository for offline demos)
                    SessionRepository  -> FirestoreSessionRepository (FakeSessionRepository for tests)
di/AppContainer     manual dependency injection: the one place implementations are chosen
ui/theme            colours, type, spacing (Dimens); screens never use raw values
ui/components       shared buttons, cards, text fields, dropdowns, maps, empty state (MissingContent)
ui/map              location permission, current location, directions URL
ui/navigation       Routes, AppNavHost (nav diagram), bottom bar
ui/<screen>         one package per screen, with its ViewModel
```
Screens talk only to the repository interfaces, so swapping Firebase for a fake changes `AppContainer` alone.

## Deferred (could-have, FR-19 to FR-22)
Reminder notifications, camera profile photo, calendar export and post-session ratings are out of scope
for 1.0.
