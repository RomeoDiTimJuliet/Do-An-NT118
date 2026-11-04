param(
    [string[]]$Tasks = @('assembleDebug', 'testDebugUnitTest', 'lintDebug'),
    [string]$JavaHome,
    [string[]]$GradleArgs = @()
)

$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
$savedJavaHome = $env:JAVA_HOME
$savedJavaToolOptions = $env:JAVA_TOOL_OPTIONS
$gradleExitCode = 1

try {
    if ($JavaHome) {
        $env:JAVA_HOME = (Resolve-Path -LiteralPath $JavaHome).Path
    } elseif (-not $env:JAVA_HOME) {
        $candidates = @(
            (Join-Path $env:ProgramFiles 'Android/Android Studio/jbr')
        )
        $jdkRoot = Join-Path $env:USERPROFILE '.jdks'
        if (Test-Path -LiteralPath $jdkRoot) {
            $candidates += Get-ChildItem -LiteralPath $jdkRoot -Directory |
                Sort-Object Name -Descending | Select-Object -ExpandProperty FullName
        }
        $env:JAVA_HOME = $candidates | Where-Object {
            Test-Path -LiteralPath (Join-Path $_ 'bin/java.exe')
        } | Select-Object -First 1
    }

    if ($env:JAVA_HOME -and -not (Test-Path -LiteralPath (Join-Path $env:JAVA_HOME 'bin/java.exe'))) {
        throw "No java.exe found under JAVA_HOME: $env:JAVA_HOME"
    }

    $socketDirectory = Join-Path $projectRoot '.gradle'
    [System.IO.Directory]::CreateDirectory($socketDirectory) | Out-Null
    $socketOption = '-Djdk.net.unixdomain.tmpdir="' + $socketDirectory + '"'
    $env:JAVA_TOOL_OPTIONS = (@($savedJavaToolOptions, $socketOption) |
        Where-Object { $_ }) -join ' '

    Push-Location -LiteralPath $projectRoot
    try {
        & (Join-Path $projectRoot 'gradlew.bat') --no-daemon --console=plain @Tasks @GradleArgs
        $gradleExitCode = $LASTEXITCODE
    } finally {
        Pop-Location
    }
} finally {
    $env:JAVA_HOME = $savedJavaHome
    $env:JAVA_TOOL_OPTIONS = $savedJavaToolOptions
}

exit $gradleExitCode
