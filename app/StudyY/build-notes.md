# StudyY builds

Run the local build helper from PowerShell:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\tools\build.ps1
```

The default tasks are `assembleDebug`, `testDebugUnitTest`, and `lintDebug`. From an existing PowerShell session, individual tasks and Gradle options can be selected:

```powershell
& .\tools\build.ps1 -Tasks @('assembleDebug') -GradleArgs @('--stacktrace')
& .\tools\build.ps1 -JavaHome 'C:\Program Files\Android\Android Studio\jbr' -Tasks @('help')
```

The helper uses `JAVA_HOME` when supplied, otherwise discovers Android Studio's bundled JBR or a JDK in `%USERPROFILE%\.jdks`. Java 25 is available with this project's Android Studio installation. Application Java source and target compatibility remain Java 11. AGP remains 9.3.3, Gradle remains 9.5.0, compile/target SDK remain 37, and minimum SDK remains 24.

## Windows selector failure

On this host, JBR 25.0.2, JBR 21.0.11, and Temurin 25.0.3 all fail before project configuration with `java.io.IOException: Unable to establish loopback connection`, caused by `UnixDomainSockets.connect0: Invalid argument`. Ordinary TCP loopback works. Both Windows selector implementations prefer a Unix-domain socket for their wakeup pipe. Selecting `sun.nio.ch.WindowsSelectorProvider` does not avoid it.

`javap -p -c sun.nio.ch.UnixDomainSocketsUtil` confirms that Windows reads `jdk.net.unixdomain.tmpdir`, then `TEMP`, then `java.io.tmpdir`. This host's default `TEMP` uses the short path `C:\Users\ADMINI~1\AppData\Local\Temp`. Setting `jdk.net.unixdomain.tmpdir` to the project's `.gradle` directory makes Gradle start successfully. The helper supplies an absolute normal path through process-local `JAVA_TOOL_OPTIONS` so the wrapper client, daemon, and workers inherit it. `gradle.properties` also supplies the relative `.gradle` path to the daemon. The helper restores the caller's environment before exiting; it does not change OS or user settings.

To reproduce the working route manually from the project directory:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
$env:JAVA_TOOL_OPTIONS = '-Djdk.net.unixdomain.tmpdir=C:/Users/Administrator/AndroidStudioProjects/StudyY/.gradle'
.\gradlew.bat --no-daemon --console=plain assembleDebug testDebugUnitTest lintDebug
```

ViewBinding and BuildConfig generation are enabled. Direct Java API artifacts are pinned to stable Navigation Fragment/UI 2.10.2, Fragment 1.9.1, and RecyclerView 1.4.0. No navigation KTX artifacts are required by the app's Java sources.

Reports are under `app/build/reports/tests/testDebugUnitTest/` and `app/build/reports/lint-results-debug.html`. The debug APK is `app/build/outputs/apk/debug/app-debug.apk`.
