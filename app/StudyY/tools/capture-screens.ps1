[CmdletBinding()]
param(
    [string]$Serial = 'emulator-5554',
    [string]$AdbPath,
    [ValidateRange(250, 10000)]
    [int]$SettleMilliseconds = 250
)

$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
$apkPath = Join-Path $projectRoot 'app/build/outputs/apk/debug/app-debug.apk'
$inventoryPath = Join-Path $projectRoot 'design/figma-inventory.json'
$outputDirectory = Join-Path $projectRoot 'design/screenshots/app'

if (-not $AdbPath) {
    $sdkRoot = $env:ANDROID_HOME
    if (-not $sdkRoot) {
        $sdkRoot = $env:ANDROID_SDK_ROOT
    }
    if (-not $sdkRoot) {
        $sdkProperty = Get-Content -LiteralPath (Join-Path $projectRoot 'local.properties') |
            Where-Object { $_ -match '^sdk\.dir=' } | Select-Object -First 1
        if ($sdkProperty) {
            $sdkRoot = $sdkProperty.Substring(8).Replace('\:', ':').Replace('\\', '\')
        }
    }
    if (-not $sdkRoot) {
        $sdkRoot = Join-Path $env:LOCALAPPDATA 'Android/Sdk'
    }
    $AdbPath = Join-Path $sdkRoot 'platform-tools/adb.exe'
}
foreach ($requiredPath in @($AdbPath, $apkPath, $inventoryPath)) {
    if (-not (Test-Path -LiteralPath $requiredPath -PathType Leaf)) {
        throw "Required file missing: $requiredPath"
    }
}

function Invoke-CaptureAdb {
    param([string[]]$AdbArguments)

    $output = @(& $AdbPath -s $Serial @AdbArguments 2>&1)
    if ($LASTEXITCODE -ne 0) {
        throw "adb $($AdbArguments -join ' ') failed: $($output -join [Environment]::NewLine)"
    }
    return $output
}

function Assert-CaptureDimensions {
    param([string]$ImagePath)

    $bytes = [System.IO.File]::ReadAllBytes($ImagePath)
    if ($bytes.Length -lt 24 -or
        [BitConverter]::ToString($bytes, 0, 8) -ne '89-50-4E-47-0D-0A-1A-0A' -or
        [System.Text.Encoding]::ASCII.GetString($bytes, 12, 4) -ne 'IHDR') {
        throw "Invalid PNG: $ImagePath"
    }
    $width = [int]$bytes[16] * 16777216 + [int]$bytes[17] * 65536 + [int]$bytes[18] * 256 + [int]$bytes[19]
    $height = [int]$bytes[20] * 16777216 + [int]$bytes[21] * 65536 + [int]$bytes[22] * 256 + [int]$bytes[23]
    if ($width -ne 393 -or $height -ne 852) {
        throw "Expected 393x852, captured $($width)x$($height): $ImagePath"
    }
}

$inventory = Get-Content -LiteralPath $inventoryPath -Raw -Encoding UTF8 | ConvertFrom-Json
$screens = @($inventory.screens)
$screenIds = @($screens | ForEach-Object { [string]$_.id })
if ($screens.Count -ne 87 -or @($screenIds | Sort-Object -Unique).Count -ne 87) {
    throw 'The inventory must contain exactly 87 unique screen IDs.'
}
foreach ($screen in $screens) {
    if ($screen.id -notmatch '^422:[0-9]+$' -or [int]$screen.width -ne 393 -or [int]$screen.height -ne 852) {
        throw "Invalid inventory screen or dimensions: $($screen.id)"
    }
}

$bootStatus = Invoke-CaptureAdb -AdbArguments @('shell', 'getprop', 'sys.boot_completed')
if (($bootStatus -join '').Trim() -ne '1') {
    throw "$Serial has not completed boot."
}
Invoke-CaptureAdb -AdbArguments @('shell', 'wm', 'size', '393x852') | Out-Null
Invoke-CaptureAdb -AdbArguments @('shell', 'wm', 'density', '160') | Out-Null
$sizeResult = Invoke-CaptureAdb -AdbArguments @('shell', 'wm', 'size')
$densityResult = Invoke-CaptureAdb -AdbArguments @('shell', 'wm', 'density')
if (-not ($sizeResult -match '^Override size: 393x852\s*$') -or
    -not ($densityResult -match '^Override density: 160\s*$')) {
    throw 'The emulator viewport is not 393x852 at density 160.'
}

Write-Host "Installing existing APK on $Serial..."
$installResult = Invoke-CaptureAdb -AdbArguments @('install', '-r', '-t', $apkPath)
if (-not ($installResult -match '^Success\s*$')) {
    throw "APK installation did not report success: $($installResult -join '; ')"
}
Invoke-CaptureAdb -AdbArguments @('shell', 'input', 'keyevent', 'KEYCODE_WAKEUP') | Out-Null
Invoke-CaptureAdb -AdbArguments @('shell', 'wm', 'dismiss-keyguard') | Out-Null
[System.IO.Directory]::CreateDirectory($outputDirectory) | Out-Null
$capturedCount = 0
foreach ($screenId in $screenIds) {
    $fileName = $screenId.Replace(':', '_') + '.png'
    $imagePath = Join-Path $outputDirectory $fileName
    $remotePath = '/data/local/tmp/studyy-capture.png'
    $launchResult = Invoke-CaptureAdb -AdbArguments @(
        'shell', 'am', 'start', '-W', '-S', '-n', 'com.doan.studyy/.MainActivity',
        '--es', 'screen_id', $screenId
    )
    if (-not ($launchResult -match '^Status: ok\s*$') -or $launchResult -match '^Error:') {
        throw "Screen $screenId failed to start: $($launchResult -join '; ')"
    }
    Start-Sleep -Milliseconds $SettleMilliseconds
    Invoke-CaptureAdb -AdbArguments @('shell', 'screencap', '-p', $remotePath) | Out-Null
    Invoke-CaptureAdb -AdbArguments @('pull', $remotePath, $imagePath) | Out-Null
    Assert-CaptureDimensions -ImagePath $imagePath
    $capturedCount++
    Write-Host "[$capturedCount/87] $fileName verified 393x852"
}

foreach ($screenId in $screenIds) {
    Assert-CaptureDimensions -ImagePath (Join-Path $outputDirectory ($screenId.Replace(':', '_') + '.png'))
}
[pscustomobject]@{
    Captured = $capturedCount
    Expected = 87
    Dimensions = '393x852'
    Density = 160
    Serial = $Serial
    OutputDirectory = $outputDirectory
}
