# StudyY Android UI

## Scope

- Java 11 and XML Views (View Binding) in the single `:app` module, MVVM with `ViewModel` + `LiveData`.
- Navigation Component for all screens; Room (`StudyYDb`) for the local cache.
- Networking with OkHttp + Retrofit (`ApiClient`, refresh-token single-flight); backend base URL from `studyyApiBaseUrl`.
- Features: auth (password, Google, passkey), study timer, flashcard, test practice, calendar (.ics), groups,
  group chat (3 s polling), meeting rooms (LiveKit), statistics (MPAndroidChart), FCM notifications, ban/lock screen.

## Structure

- `core/` network (`ApiClient`, `ApiService`), auth/token storage, shared UI helpers.
- `features/<feature>/{ui,viewmodel,data,tracking}` one package per feature (auth, ban, calendar, flashcard, group,
  home, message, mission, notifications, room, splash, statistics, study, test).
- `data/local/db/StudyYDb` Room database.
- `tools/` build helper scripts (`build.ps1`) and Figma asset scripts used while the screens were first drawn.

## Verification

On Windows set `JAVA_HOME` to JDK 21 and the loopback workaround, then:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
$env:JAVA_TOOL_OPTIONS = '-Djdk.net.unixdomain.tmpdir=C:/temp/afunix'
.\gradlew.bat --no-daemon --console=plain assembleDebug testDebugUnitTest lintDebug
```

- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`.
- Unit tests (JVM): about 470 (`ApiClientTest` covers refresh single-flight and 401 handling with `MockWebServer`).
- Release builds are signed by the GitHub Actions workflow `android-release.yml` (see `docs/android-ci-release.md`).

## Known limits

- No map screens (out of scope).
- Group chat uses polling, not push or WebSocket; FCM is used only for notifications.
- Pixel-perfect match with the original Figma frames was not a goal of the final version.
