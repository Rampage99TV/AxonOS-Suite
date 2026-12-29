[CmdletBinding()]
param(
    [string[]]$Mods,
    [string[]]$Mc,
    [ValidateSet('both', 'fabric', 'neoforge')]
    [string]$Loader,
    [string]$CoreVersion,
    [string]$KeybindsVersion,
    [string]$LootVersion,
    [string]$StagesVersion,
    [string]$ItemsVersion,
    [string]$UnifyVersion,
    [string]$CheckVersion,
    [string]$RecipesVersion,
    [ValidateSet('keep', 'patch', 'minor', 'major')]
    [string]$Bump,
    [switch]$SkipTests,
    [switch]$Last,
    [string]$OutDir,
    [string]$WorkDir,
    [switch]$NoOpen
)

$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'

$Lines = [ordered]@{
    '1.21.1' = 'main'
    '26.1'   = 'mc/26.1'
    '26.2'   = 'mc/26.2'
    '26.3'   = 'mc/26.3'
    '26.4'   = 'mc/26.4'
}
$AllMods = @('core', 'keybinds', 'loot', 'recipes', 'stages', 'items', 'unify', 'check' |
    Where-Object { $_ -eq 'core' -or (Test-Path (Join-Path $PSScriptRoot "modules/$_")) })
$AllLoaders = @('fabric', 'neoforge')

function Get-ModFolder([string]$mod) { if ($mod -eq 'core') { 'core' } else { "modules/$mod" } }
function Get-ModProject([string]$mod) { if ($mod -eq 'core') { ':core' } else { ":modules:$mod" } }

$Repo = $PSScriptRoot
$RepoName = Split-Path $Repo -Leaf
if (-not $OutDir) { $OutDir = Join-Path $Repo 'dist' }
if (-not $WorkDir) { $WorkDir = Join-Path (Split-Path $Repo -Parent) "$RepoName-builds" }
$SettingsFile = Join-Path $Repo '.build-local.json'

function Invoke-Git {
    $out = & git -C $Repo @args
    if ($LASTEXITCODE -ne 0) { throw "git $($args -join ' ') failed (exit $LASTEXITCODE)" }
    $out
}

function Get-Prop([string]$file, [string]$key) {
    if (-not (Test-Path $file)) { return $null }
    foreach ($line in Get-Content $file) {
        if ($line -match "^\s*$([regex]::Escape($key))\s*=\s*(.*?)\s*$") { return $Matches[1] }
    }
    $null
}

function Get-BranchProp([string]$branch, [string]$path, [string]$key) {
    $ErrorActionPreference = 'Continue'
    $text = & git -C $Repo show "${branch}:$path" 2>$null
    if ($LASTEXITCODE -ne 0) { $text = & git -C $Repo show "origin/${branch}:$path" 2>$null }
    if ($LASTEXITCODE -ne 0) { return $null }
    foreach ($line in $text) {
        if ($line -match "^\s*$([regex]::Escape($key))\s*=\s*(.*?)\s*$") { return $Matches[1] }
    }
    $null
}

function Read-Settings {
    if (Test-Path $SettingsFile) {
        try { return Get-Content $SettingsFile -Raw | ConvertFrom-Json } catch { Write-Warning "Ignoring unreadable $SettingsFile" }
    }
    [pscustomobject]@{}
}

function Get-Setting($settings, [string]$name) {
    if ($settings.PSObject.Properties[$name]) { $settings.$name } else { $null }
}

function Resolve-Choice([string[]]$raw, [string[]]$options, [string]$what) {
    $picked = New-Object System.Collections.Generic.List[string]
    foreach ($token in (($raw -join ',') -split '[,;\s]+' | Where-Object { $_ })) {
        $t = $token.Trim().ToLowerInvariant()
        if ($t -eq 'all' -or $t -eq 'a') { return $options }
        if ($t -match '^\d+$' -and [int]$t -ge 1 -and [int]$t -le $options.Count) { $t = $options[[int]$t - 1] }
        elseif ($what -like 'Minecraft*' -and $t -match '^(\d+\.\d+)\.\d+$' -and $options -contains $Matches[1]) { $t = $Matches[1] }
        elseif ($t -like 'mc/*') { $t = $t.Substring(3) }
        elseif ($t -eq 'main') { $t = '1.21.1' }
        if ($options -notcontains $t) { throw "Unknown $what '$token'. Choose from: $($options -join ', ')" }
        if (-not $picked.Contains($t)) { $picked.Add($t) }
    }
    , $picked.ToArray()
}

function Ask-Choice([string]$title, [string[]]$options, [string[]]$default, [switch]$Multi) {
    Write-Host ''
    Write-Host $title -ForegroundColor Cyan
    for ($i = 0; $i -lt $options.Count; $i++) { Write-Host ("  {0}) {1}" -f ($i + 1), $options[$i]) }
    $hint = if ($Multi) { 'numbers or names separated by commas, a = all' } else { 'number or name' }
    while ($true) {
        $answer = Read-Host "  Choice ($hint) [Enter = $($default -join ', ')]"
        if (-not $answer) { return $default }
        try {
            $r = Resolve-Choice @($answer) $options $title
            if (-not $Multi -and $r.Count -ne 1) { throw 'Pick one.' }
            if ($r.Count -gt 0) { return $r }
        } catch { Write-Host "  $($_.Exception.Message)" -ForegroundColor Yellow }
    }
}

function Test-Version([string]$v) { $v -match '^[0-9A-Za-z.+_-]+$' }

function Split-Version([string]$v) {
    if ($v -match '^(\d+)\.(\d+)\.(\d+)') { return @([int]$Matches[1], [int]$Matches[2], [int]$Matches[3]) }
    if ($v -match '^(\d+)\.(\d+)$') { return @([int]$Matches[1], [int]$Matches[2], 0) }
    $null
}

function Step-Version([string]$v, [string]$part) {
    $n = Split-Version $v
    if (-not $n -or $part -eq 'keep') { return $v }
    switch ($part) {
        'major' { "$($n[0] + 1).0.0" }
        'minor' { "$($n[0]).$($n[1] + 1).0" }
        default { "$($n[0]).$($n[1]).$($n[2] + 1)" }
    }
}

function Get-NewerVersion([string]$a, [string]$b) {
    $na = Split-Version $a; $nb = Split-Version $b
    if (-not $nb) { return $a }
    if (-not $na) { return $b }
    for ($i = 0; $i -lt 3; $i++) {
        if ($nb[$i] -gt $na[$i]) { return $b }
        if ($nb[$i] -lt $na[$i]) { return $a }
    }
    $a
}

function Set-ModVersion([string]$file, [string]$version) {
    if (-not (Test-Path $file)) { return $false }
    $text = [IO.File]::ReadAllText($file)
    $pattern = '(?m)^(\s*mod_version\s*=[ \t]*)[^\r\n]*'
    if ($text -notmatch $pattern) { return $false }
    $new = [regex]::Replace($text, $pattern, { param($m) $m.Groups[1].Value + $version })
    if ($new -ne $text) { [IO.File]::WriteAllText($file, $new, (New-Object Text.UTF8Encoding $false)) }
    $true
}

function Get-JdkMajor([string]$jdkHome) {
    $release = Join-Path $jdkHome 'release'
    if (-not (Test-Path (Join-Path $jdkHome 'bin\java.exe')) -or -not (Test-Path $release)) { return $null }
    $line = Select-String -Path $release -Pattern '^JAVA_VERSION="(\d+)' | Select-Object -First 1
    if ($line) { [int]$line.Matches[0].Groups[1].Value } else { $null }
}

function Find-Jdk([int]$major, $settings) {
    $jdks = Get-Setting $settings 'jdks'
    if ($jdks -and $jdks.PSObject.Properties["$major"]) {
        $p = $jdks."$major"
        if ((Get-JdkMajor $p) -eq $major) { return $p }
        Write-Warning "JDK path for Java $major in .build-local.json is not a Java $major JDK: $p"
    }
    if ($env:JAVA_HOME -and (Get-JdkMajor $env:JAVA_HOME) -eq $major) { return $env:JAVA_HOME }

    $roots = @(
        "$env:ProgramFiles\Eclipse Adoptium", "$env:ProgramFiles\Java", "$env:ProgramFiles\Microsoft",
        "$env:ProgramFiles\Zulu", "$env:ProgramFiles\BellSoft", "$env:ProgramFiles\Amazon Corretto",
        "$env:LOCALAPPDATA\Programs\Eclipse Adoptium", "$env:USERPROFILE\.jdks", "$env:USERPROFILE\.gradle\jdks",
        "$env:LOCALAPPDATA\AxonOS\jdks"
    )
    foreach ($root in $roots) {
        if (-not (Test-Path $root)) { continue }
        $found = Get-ChildItem $root -Directory -ErrorAction SilentlyContinue |
            Sort-Object Name -Descending |
            Where-Object { (Get-JdkMajor $_.FullName) -eq $major } |
            Select-Object -First 1
        if ($found) { return $found.FullName }
    }

    $dest = "$env:LOCALAPPDATA\AxonOS\jdks"
    New-Item -ItemType Directory -Force $dest | Out-Null
    $zip = Join-Path $env:TEMP "axonos-temurin-$major.zip"
    Write-Host "Java $major not found: downloading Eclipse Temurin $major into $dest ..." -ForegroundColor Yellow
    [Net.ServicePointManager]::SecurityProtocol = [Net.ServicePointManager]::SecurityProtocol -bor [Net.SecurityProtocolType]::Tls12
    Invoke-WebRequest -UseBasicParsing -OutFile $zip `
        "https://api.adoptium.net/v3/binary/latest/$major/ga/windows/x64/jdk/hotspot/normal/eclipse"
    Expand-Archive -Path $zip -DestinationPath $dest -Force
    Remove-Item $zip -Force
    $found = Get-ChildItem $dest -Directory | Where-Object { (Get-JdkMajor $_.FullName) -eq $major } | Select-Object -First 1
    if (-not $found) { throw "Could not install Java $major. Install it, or set its path in .build-local.json: { `"jdks`": { `"$major`": `"C:\\path\\to\\jdk`" } }" }
    $found.FullName
}

function Get-BuildDir([string]$branch, [string]$current) {
    if ($branch -eq $current) {
        Write-Host "  $branch is checked out: building your working copy (uncommitted changes included)"
        return $Repo
    }
    & git -C $Repo rev-parse --verify --quiet "refs/heads/$branch" > $null
    $hasLocal = $LASTEXITCODE -eq 0
    & git -C $Repo rev-parse --verify --quiet "refs/remotes/origin/$branch" > $null
    $hasRemote = $LASTEXITCODE -eq 0
    if (-not $hasLocal -and -not $hasRemote) { throw "Branch $branch exists neither locally nor on origin." }

    $ref = if ($hasLocal) { $branch } else { "origin/$branch" }
    if ($hasLocal -and $hasRemote) {
        & git -C $Repo merge-base --is-ancestor $branch "origin/$branch"
        if ($LASTEXITCODE -eq 0) { $ref = "origin/$branch" }
    }
    $sha = (Invoke-Git rev-parse "$ref^{commit}") | Select-Object -First 1
    $dir = Join-Path $WorkDir ($branch -replace '[/\\]', '-')

    if (Test-Path (Join-Path $dir '.git')) {
        & git -C $dir checkout --quiet --detach --force $sha
        if ($LASTEXITCODE -ne 0) { throw "Could not update the worktree $dir" }
    } else {
        New-Item -ItemType Directory -Force $WorkDir | Out-Null
        & git -C $Repo worktree prune
        & git -C $Repo worktree add --quiet --detach --force $dir $sha
        if ($LASTEXITCODE -ne 0) { throw "Could not create the worktree $dir" }
    }
    Write-Host "  $branch -> $ref ($($sha.Substring(0, 8))) in $dir"
    $dir
}

$settings = Read-Settings
$lastMods = Get-Setting $settings 'mods'; if (-not $lastMods) { $lastMods = $AllMods }
$lastMc = Get-Setting $settings 'mc'; if (-not $lastMc) { $lastMc = @($Lines.Keys) }
$lastLoader = Get-Setting $settings 'loader'; if (-not $lastLoader) { $lastLoader = 'both' }
$lastVersions = Get-Setting $settings 'versions'
$lastSkipTests = [bool](Get-Setting $settings 'skipTests')

$versionParams = @{ core = $CoreVersion; keybinds = $KeybindsVersion; loot = $LootVersion; recipes = $RecipesVersion; stages = $StagesVersion; items = $ItemsVersion; unify = $UnifyVersion; check = $CheckVersion }
$anyVersionParam = @($versionParams.Values | Where-Object { $_ }).Count -gt 0
$interactive = -not ($Mods -or $Mc -or $Loader -or $anyVersionParam -or $Last)

Write-Host 'AxonOS build' -ForegroundColor Green
if ($interactive) {
    $Mods = @(Ask-Choice 'Mods to build' $AllMods $lastMods -Multi)
    $Mc = @(Ask-Choice 'Minecraft versions' @($Lines.Keys) $lastMc -Multi)
    $Loader = @(Ask-Choice 'Loader' @('both', 'fabric', 'neoforge') @($lastLoader))[0]
} else {
    $Mods = @(if ($Mods) { Resolve-Choice $Mods $AllMods 'mod' } else { $lastMods })
    $Mc = @(if ($Mc) { Resolve-Choice $Mc @($Lines.Keys) 'Minecraft version' } else { $lastMc })
    if (-not $Loader) { $Loader = $lastLoader }
    if ($Last -and -not $PSBoundParameters.ContainsKey('SkipTests')) { $SkipTests = $lastSkipTests }
}

$versions = @{}
$oldVersions = @{}
foreach ($mod in $Mods) {
    $lastVer = if ($lastVersions -and $lastVersions.PSObject.Properties[$mod]) { $lastVersions.$mod } else { $null }
    $inRepo = Get-Prop (Join-Path $Repo "$(Get-ModFolder $mod)/gradle.properties") 'mod_version'
    if (-not $inRepo) { $inRepo = Get-BranchProp $Lines[$Mc[0]] "$(Get-ModFolder $mod)/gradle.properties" 'mod_version' }
    $currentVer = Get-NewerVersion $inRepo $lastVer
    $oldVersions[$mod] = $inRepo
    $value = $versionParams[$mod]
    if ($interactive) {
        if ($versions.Count -eq 0) { Write-Host ''; Write-Host 'Versions' -ForegroundColor Cyan }
        $patch = Step-Version $currentVer 'patch'
        $canStep = $patch -ne $currentVer
        while ($true) {
            if ($canStep) {
                $answer = (Read-Host ("  {0} {1} [Enter = {2}, 2 = {3}, 3 = {4}, 0 = keep {1}, or type a version]" -f `
                    $mod, $currentVer, $patch, (Step-Version $currentVer 'minor'), (Step-Version $currentVer 'major'))).Trim()
            } else {
                $answer = (Read-Host "  $mod $currentVer [Enter = keep, or type a version]").Trim()
            }
            if (-not $answer -or $answer -eq '1') { $value = if ($canStep) { $patch } else { $currentVer }; break }
            if ($answer -eq '2') { $value = Step-Version $currentVer 'minor'; break }
            if ($answer -eq '3') { $value = Step-Version $currentVer 'major'; break }
            if ($answer -eq '0' -or $answer -eq '-') { $value = $currentVer; break }
            if (Test-Version $answer) { $value = $answer; break }
            Write-Host '  Use letters, digits, dots, +, _ or - only.' -ForegroundColor Yellow
        }
    } elseif (-not $value) {
        $value = Step-Version $currentVer $(if ($Bump) { $Bump } else { 'keep' })
    }
    if (-not $value) { throw "No version found for ${mod}: set mod_version in $(Get-ModFolder $mod)/gradle.properties" }
    if (-not (Test-Version $value)) { throw "Invalid version for ${mod}: $value" }
    $versions[$mod] = $value
}

if ($interactive) {
    $answer = Read-Host "`nSkip unit tests? (y/n) [Enter = $(if ($lastSkipTests) { 'y' } else { 'n' })]"
    $SkipTests = if ($answer) { $answer -match '^[yYsS]' } else { $lastSkipTests }
}

$loaders = if ($Loader -eq 'both') { $AllLoaders } else { @($Loader) }

$savedVersions = [ordered]@{}
if ($lastVersions) { foreach ($p in $lastVersions.PSObject.Properties) { $savedVersions[$p.Name] = $p.Value } }
foreach ($mod in $Mods) { $savedVersions[$mod] = $versions[$mod] }
$newSettings = [ordered]@{
    mods = @($Mods); mc = @($Mc); loader = $Loader; skipTests = [bool]$SkipTests; versions = $savedVersions
}
$jdkSetting = Get-Setting $settings 'jdks'
if ($jdkSetting) { $newSettings.jdks = $jdkSetting }
$newSettings | ConvertTo-Json -Depth 4 | Set-Content -Encoding UTF8 $SettingsFile

Write-Host ''
Write-Host "Mods:      $($Mods -join ', ')"
Write-Host "Minecraft: $($Mc -join ', ')"
Write-Host "Loader:    $Loader"
Write-Host ("Versions:  " + (($Mods | ForEach-Object { if ($oldVersions[$_] -and $oldVersions[$_] -ne $versions[$_]) { "$_ $($oldVersions[$_]) -> $($versions[$_])" } else { "$_ $($versions[$_])" } }) -join ', '))
if ($SkipTests) { Write-Host 'Tests:     skipped' }

$current = (& git -C $Repo branch --show-current) | Select-Object -First 1
$branches = @($Mc | ForEach-Object { $Lines[$_] })
Write-Host "`nFetching $($branches -join ', ') from origin ..."
$refspecs = @($branches | ForEach-Object { "+refs/heads/${_}:refs/remotes/origin/$_" })
& git -C $Repo fetch --quiet origin @refspecs
if ($LASTEXITCODE -ne 0) { Write-Warning 'git fetch failed: building with the branches you already have.' }

$results = New-Object System.Collections.Generic.List[object]
$savedJavaHome = $env:JAVA_HOME
foreach ($mcVersion in $Mc) {
    $branch = $Lines[$mcVersion]
    $started = Get-Date
    Write-Host "`n=== Minecraft $mcVersion ($branch) ===" -ForegroundColor Green
    $status = 'failed'
    $jars = @()
    try {
        $dir = Get-BuildDir $branch $current
        $java = [int](Get-Prop (Join-Path $dir 'gradle.properties') 'java_version')
        $jdk = Find-Jdk $java $settings
        Write-Host "  Java $java`: $jdk"

        $tasks = @()
        $props = @()
        foreach ($mod in $Mods) {
            $folder = Join-Path $dir (Get-ModFolder $mod)
            if (-not (Test-Path $folder)) { Write-Warning "$mod does not exist on $branch, skipped"; continue }
            $project = Get-ModProject $mod
            if (Test-Path (Join-Path $folder 'common/build.gradle')) { $tasks += "${project}:common:build" }
            foreach ($l in $loaders) {
                if (Test-Path (Join-Path $folder "$l/build.gradle")) { $tasks += "${project}:${l}:build" }
            }
            if ($versions[$mod]) { $props += "-Paxonos_${mod}_version=$($versions[$mod])" }
        }
        if ($tasks.Count -eq 0) { throw 'Nothing to build on this branch.' }
        $gradleArgs = $tasks + $props + @('--console=plain')
        if ($SkipTests) { $gradleArgs += @('-x', 'test') }
        Write-Host "  gradlew $($gradleArgs -join ' ')"

        $env:JAVA_HOME = $jdk
        Push-Location $dir
        try { & (Join-Path $dir 'gradlew.bat') @gradleArgs } finally { Pop-Location }
        if ($LASTEXITCODE -ne 0) { throw "Gradle failed (exit $LASTEXITCODE)" }

        $target = Join-Path $OutDir "mc$mcVersion"
        New-Item -ItemType Directory -Force $target | Out-Null
        Get-ChildItem $target -Filter 'axonos_*.jar' -ErrorAction SilentlyContinue | Remove-Item -Force
        foreach ($mod in $Mods) {
            $folder = Join-Path $dir (Get-ModFolder $mod)
            if (-not (Test-Path $folder)) { continue }
            $version = $versions[$mod]
            foreach ($l in $loaders) {
                $jar = Join-Path $folder "$l/build/libs/axonos_$mod-$l-$version.jar"
                if (-not (Test-Path $jar)) { continue }
                $name = "axonos_$mod-$l-mc$mcVersion-$version.jar"
                Copy-Item $jar (Join-Path $target $name) -Force
                $jars += $name
            }
        }
        $status = 'ok'
    } catch {
        Write-Host "  $($_.Exception.Message)" -ForegroundColor Red
    } finally {
        $env:JAVA_HOME = $savedJavaHome
    }
    $results.Add([pscustomobject]@{
        Minecraft = $mcVersion
        Result    = $status
        Time      = '{0:mm\:ss}' -f ((Get-Date) - $started)
        Jars      = $jars.Count
    })
    foreach ($j in $jars) { Write-Host "  + $j" }
}

if (@($results | Where-Object { $_.Result -eq 'ok' }).Count -gt 0) {
    $updated = @()
    foreach ($mod in $Mods) {
        if ($oldVersions[$mod] -eq $versions[$mod]) { continue }
        if (Set-ModVersion (Join-Path $Repo "$(Get-ModFolder $mod)/gradle.properties") $versions[$mod]) { $updated += "$mod $($versions[$mod])" }
        else { Write-Warning "Could not write mod_version for $mod in $(Get-ModFolder $mod)/gradle.properties" }
    }
    if ($updated.Count -gt 0) { Write-Host "`ngradle.properties updated: $($updated -join ', ')" -ForegroundColor Green }
}

Write-Host ''
foreach ($r in $results) {
    $color = if ($r.Result -eq 'ok') { 'Green' } else { 'Red' }
    Write-Host ('  Minecraft {0,-8} {1,-7} {2}  {3} jar(s)' -f $r.Minecraft, $r.Result, $r.Time, $r.Jars) -ForegroundColor $color
}
Write-Host "Jars in: $OutDir" -ForegroundColor Green
if (-not $NoOpen -and (Test-Path $OutDir)) { Invoke-Item $OutDir }
if (@($results | Where-Object { $_.Result -ne 'ok' }).Count -gt 0) { exit 1 }
