[CmdletBinding()]
param(
    [string]$SdkRoot,
    [ValidatePattern('^[A-Za-z0-9_.-]+$')]
    [string]$AvdName = 'Pixel_6',
    [ValidateRange(5554, 5682)]
    [int]$Port = 5554,
    [ValidateRange(30, 600)]
    [int]$BootTimeoutSeconds = 180
)

$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot

if (-not $SdkRoot) {
    $SdkRoot = $env:ANDROID_HOME
}
if (-not $SdkRoot) {
    $SdkRoot = $env:ANDROID_SDK_ROOT
}
if (-not $SdkRoot) {
    $localProperties = Join-Path $projectRoot 'local.properties'
    if (Test-Path -LiteralPath $localProperties) {
        $sdkProperty = Get-Content -LiteralPath $localProperties |
            Where-Object { $_ -match '^sdk\.dir=' } | Select-Object -First 1
        if ($sdkProperty) {
            $SdkRoot = $sdkProperty.Substring(8).Replace('\:', ':').Replace('\\', '\')
        }
    }
}
if (-not $SdkRoot) {
    $SdkRoot = Join-Path $env:LOCALAPPDATA 'Android/Sdk'
}

$SdkRoot = (Resolve-Path -LiteralPath $SdkRoot).Path
$adb = Join-Path $SdkRoot 'platform-tools/adb.exe'
$emulator = Join-Path $SdkRoot 'emulator/emulator.exe'
foreach ($toolPath in @($adb, $emulator)) {
    if (-not (Test-Path -LiteralPath $toolPath -PathType Leaf)) {
        throw "Android SDK tool not found: $toolPath"
    }
}
if ($Port % 2 -ne 0) {
    throw 'The emulator console port must be even.'
}

function Invoke-Adb {
    param([string[]]$AdbArguments)

    $output = & $adb @AdbArguments 2>&1
    if ($LASTEXITCODE -ne 0) {
        throw "adb $($AdbArguments -join ' ') failed: $($output -join [Environment]::NewLine)"
    }
    return $output
}

$availableAvds = & $emulator -list-avds
if ($LASTEXITCODE -ne 0 -or $availableAvds -notcontains $AvdName) {
    throw "AVD '$AvdName' is unavailable. Available AVDs: $($availableAvds -join ', ')"
}

Invoke-Adb -AdbArguments @('start-server') | Out-Null
$deviceLines = @(Invoke-Adb -AdbArguments @('devices'))
$serial = $null
foreach ($deviceLine in $deviceLines) {
    if ($deviceLine -match '^(emulator-[0-9]+)\s+device\b') {
        $candidateSerial = $Matches[1]
        $runningAvd = @(Invoke-Adb -AdbArguments @('-s', $candidateSerial, 'emu', 'avd', 'name'))
        if (@($runningAvd | ForEach-Object { "$_".Trim() }) -contains $AvdName) {
            $serial = $candidateSerial
            break
        }
    }
}

$emulatorProcess = $null
$logDirectory = Join-Path $projectRoot '.gradle/verification'
if (-not $serial) {
    $serial = "emulator-$Port"
    if ($deviceLines -match "^$serial\s+") {
        throw "$serial is occupied by another or offline emulator. Wait for it or select another even -Port."
    }
    $activeEmulators = @(Get-CimInstance Win32_Process | Where-Object {
        $_.Name -like '*emulator*' -or $_.Name -like 'qemu*'
    } | Where-Object {
        $_.CommandLine -match ('-avd\s+' + [regex]::Escape($AvdName) + '(\s|$)')
    })
    if ($activeEmulators.Count -gt 0) {
        throw "AVD '$AvdName' is starting or unavailable to adb. Wait for it before retrying."
    }
    [System.IO.Directory]::CreateDirectory($logDirectory) | Out-Null
    $launchArguments = @(
        '-avd', $AvdName, '-port', $Port, '-no-window', '-no-audio',
        '-no-snapshot', '-gpu', 'swiftshader', '-no-boot-anim'
    )
    $emulatorProcess = Start-Process -FilePath $emulator -ArgumentList $launchArguments `
        -WorkingDirectory $projectRoot -WindowStyle Hidden `
        -RedirectStandardOutput (Join-Path $logDirectory "emulator-$Port.stdout.log") `
        -RedirectStandardError (Join-Path $logDirectory "emulator-$Port.stderr.log") -PassThru
    Write-Host "Started $AvdName as $serial, process $($emulatorProcess.Id). Logs: $logDirectory"
} else {
    Write-Host "Reusing $AvdName on $serial."
}

$deadline = [DateTime]::UtcNow.AddSeconds($BootTimeoutSeconds)
$nextProgress = [DateTime]::UtcNow
$booted = $false
while ([DateTime]::UtcNow -lt $deadline) {
    if ($emulatorProcess -and $emulatorProcess.HasExited) {
        throw "Emulator exited with code $($emulatorProcess.ExitCode). Inspect $logDirectory."
    }
    $deviceLines = @(Invoke-Adb -AdbArguments @('devices'))
    if ($deviceLines -match "^$serial\s+device\b") {
        $bootStatus = @(Invoke-Adb -AdbArguments @('-s', $serial, 'shell', 'getprop', 'sys.boot_completed'))
        if (($bootStatus -join '').Trim() -eq '1') {
            $booted = $true
            break
        }
    }
    if ([DateTime]::UtcNow -ge $nextProgress) {
        Write-Host "Waiting for $serial to finish booting..."
        $nextProgress = [DateTime]::UtcNow.AddSeconds(15)
    }
    Start-Sleep -Seconds 2
}
if (-not $booted) {
    throw "$serial did not boot within $BootTimeoutSeconds seconds. Inspect $logDirectory."
}

$confirmedAvd = @(Invoke-Adb -AdbArguments @('-s', $serial, 'emu', 'avd', 'name'))
if (@($confirmedAvd | ForEach-Object { "$_".Trim() }) -notcontains $AvdName) {
    throw "$serial does not match requested AVD '$AvdName'."
}
Invoke-Adb -AdbArguments @('-s', $serial, 'shell', 'cmd', 'package', 'path', 'android') | Out-Null
Invoke-Adb -AdbArguments @('-s', $serial, 'shell', 'wm', 'size', '393x852') | Out-Null
Invoke-Adb -AdbArguments @('-s', $serial, 'shell', 'wm', 'density', '160') | Out-Null
Invoke-Adb -AdbArguments @('-s', $serial, 'shell', 'input', 'keyevent', 'KEYCODE_WAKEUP') | Out-Null
Invoke-Adb -AdbArguments @('-s', $serial, 'shell', 'wm', 'dismiss-keyguard') | Out-Null

$sizeResult = @(Invoke-Adb -AdbArguments @('-s', $serial, 'shell', 'wm', 'size'))
$densityResult = @(Invoke-Adb -AdbArguments @('-s', $serial, 'shell', 'wm', 'density'))
if (-not ($sizeResult -match '^Override size: 393x852\s*$') -or
    -not ($densityResult -match '^Override density: 160\s*$')) {
    throw "Viewport verification failed: $($sizeResult -join '; '); $($densityResult -join '; ')"
}

[pscustomobject]@{
    Avd = $AvdName
    Serial = $serial
    BootCompleted = $true
    Size = '393x852'
    Density = 160
    Sdk = $SdkRoot
    ApplicationTests = 'Waiting for parent readiness'
}
