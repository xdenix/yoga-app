# Локальное прослушивание bundled-голосов без сборки APK.
# Запуск из PowerShell:
#   cd f:\Project\android-app\tools
#   .\preview_voices.ps1
#   .\preview_voices.ps1 -Auto   # все демо подряд с паузой Enter

param(
    [ValidateSet("male1", "male2", "male3", "all")]
    [string] $Profile = "all",
    [switch] $Auto
)

$ErrorActionPreference = "Stop"
Add-Type -AssemblyName presentationCore | Out-Null

$AssetsRoot = (Resolve-Path (Join-Path $PSScriptRoot "..\app\src\main\assets\voice_ru")).Path

function Play-Mp3 {
    param([Parameter(Mandatory)] [string] $RelativePath)
    $full = Join-Path $AssetsRoot $RelativePath
    if (-not (Test-Path -LiteralPath $full)) {
        Write-Host "  (нет файла: $RelativePath)" -ForegroundColor DarkYellow
        return
    }
    Write-Host "  ▶ $RelativePath" -ForegroundColor Cyan
    $player = New-Object System.Windows.Media.MediaPlayer
    $uri = New-Object System.Uri((Get-Item -LiteralPath $full).FullName)
    $player.Open($uri)
    $player.Play()
    $wait = 0
    while (-not $player.NaturalDuration.HasTimeSpan -and $wait -lt 50) {
        Start-Sleep -Milliseconds 100
        $wait++
    }
    if ($player.NaturalDuration.HasTimeSpan) {
        Start-Sleep -Seconds ([math]::Ceiling($player.NaturalDuration.TimeSpan.TotalSeconds) + 0.4)
    } else {
        Start-Sleep -Seconds 3
    }
    $player.Stop()
    $player.Close()
}

function Show-DemoBlock {
    param(
        [string] $Title,
        [string[]] $Clips
    )
    Write-Host ""
    Write-Host $Title -ForegroundColor Green
    foreach ($c in $Clips) { Play-Mp3 $c }
    if (-not $Auto) {
        Read-Host "Enter — следующий блок"
    }
}

$profiles = if ($Profile -eq "all") { @("male1", "male2", "male3") } else { @($Profile) }

Write-Host "Каталог: $AssetsRoot"
Write-Host "Профили: $($profiles -join ', ')"

foreach ($p in $profiles) {
    $label = switch ($p) {
        "male1" { "Мужской 1 · спокойный баритон (Dmitry)" }
        "male2" { "Мужской 2 · глубже, медленнее (atempo 0.9)" }
        "male3" { "Мужской 3 · бодрее (atempo 1.06)" }
    }
    Show-DemoBlock $label @(
        "$p/str_squat_name.mp3",
        "$p/str_squat.mp3",
        "$p/count_3.mp3"
    )
}

Write-Host ""
Write-Host "Режим «только название» в приложении = *_name.mp3" -ForegroundColor Gray
Write-Host "«Название + описание» = полный str_squat.mp3 и т.п." -ForegroundColor Gray
Write-Host "В эмуляторе: Настройки → голос / «Что озвучивать» — там тоже есть превью при смене." -ForegroundColor Gray
