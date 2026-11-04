# StudyY Android UI

## Scope

- Java 11 and XML Views in the existing `:app` module.
- 87 primary Figma screens across 13 modules, plus the calendar dropdown overlay.
- Native Navigation Component destinations, fixed fixture content, dialogs, sheets and transient state restoration.
- Local vector, raster and font resources only; no runtime Figma URLs or backend integration.

## Structure

- `ScreenRegistry` loads the bundled screen and route registry from `app/src/main/assets/screen_registry.json`.
- `ScreenNavigator` maps registry routes to the 13 module fragments and overlay destinations.
- `ScreenContent` binds generated XML views, native inputs, toggles, click routes and saved view state.
- `DesignLayout` scales Figma coordinates to the active viewport without compounding measurements.
- `tools/generate_native_ui.mjs` regenerates layouts, drawables and registry metadata from `design/geometry` and local assets.

## Verification

Use Android Studio's bundled JBR on this Windows host:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
$env:JAVA_TOOL_OPTIONS = '-Djdk.net.unixdomain.tmpdir=C:/Users/Administrator/AndroidStudioProjects/StudyY/.gradle'
.\gradlew.bat --no-daemon --console=plain :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest
```

Latest verification:

- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`
- Unit tests: 7 passed.
- Instrumentation tests: 14 passed on Pixel 6, viewport `393x852`.
- Asset tests and verification: 5 passed; 87 contexts, 88 frames, 502 asset slots, 0 failures.
- Screenshot capture: 87/87 PNGs at `393x852`.
- Screenshot comparison: `design/screenshots/comparison.json`; mean raw RGB MAE `3.239`, mean changed-pixel rate `4.3122%`.

## Known visual limits

The remaining largest screenshot differences are the two legal screens (`422:3476`, `422:3519`), followed by `422:3437` and `422:3403`. Their header, fixed CTA, inner clipping and scroll restoration match the intended structure; native Roboto/Material text metrics wrap a few lines differently from Figma, and some small subtitle/badge text remains tighter than the reference. The comparison report is diagnostic, not a pixel-perfect acceptance gate.

All 87 primary frames have mappings, local layouts, fixture content and graph reachability from login. This is not a claim that every visual detail passes final 1:1 acceptance.

## Lint and security review

- Lint completes with zero errors, but the generated XML has 7,511 warning instances across 11 categories. Most are unused resources, font API compatibility and hardcoded fixture strings. Accessibility label, small text, overdraw and view-count warnings also remain; inspect `app/build/reports/lint-results-debug.html` before production use.
- Font variation attributes require API 28 although minimum SDK remains 24. The screenshot run uses Android 17/API 37; older API font rendering was not verified.
- The app has no Internet, camera, microphone or sensor permission and no backend credentials. Login is a fixture UI, not authentication.
- User input remains transient native view state. No business repository, database, timer service, sensor logic or network client was added.
- Debug scenario picker and `screen_id` launch extras are guarded by `BuildConfig.DEBUG`.

## Reproduce screenshots

With the Pixel 6 emulator running:

```powershell
& .\tools\capture-screens.ps1 -SettleMilliseconds 700
python .\tools\compare-screens.py
```

The comparison helper needs Pillow and NumPy. It reads local PNGs without altering them. The capture helper sets the emulator override to `393x852` at density `160`; restore defaults manually with `adb shell wm size reset` and `adb shell wm density reset` if required.

In debug builds, long-press the fixture clock or screen title to browse all primary states. Normal navigation remains available from the login screen.

## Change summary

- Replaced the template activity with a Navigation Component host and 13 fragment groups.
- Added 88 native screen/overlay XML layouts, registry metadata and 394 route bindings.
- Added local Figma asset processing/verification, screenshot tooling and the Windows JDK loopback workaround.
- Added route, study-flow, dialog/sheet, scaling, screenshot and legal scroll tests.
- Kept the original package, single-module structure and Java 11 source compatibility.

The directory has no Git repository, so no baseline Git diff or commit was created. Proposed commit message: `feat: recreate StudyY Figma screens with native Android UI and navigation`.
