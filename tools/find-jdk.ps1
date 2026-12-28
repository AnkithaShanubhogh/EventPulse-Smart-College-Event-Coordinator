# Locates a JDK 17 or newer and prints its home directory as the only output.
# Exits with code 1 when no suitable JDK is installed.
$ErrorActionPreference = 'SilentlyContinue'

$candidates = New-Object System.Collections.Generic.List[string]

function Get-ToolOutput([string]$Exe, [string]$Arguments) {
    try {
        $psi = New-Object System.Diagnostics.ProcessStartInfo
        $psi.FileName = $Exe
        $psi.Arguments = $Arguments
        $psi.UseShellExecute = $false
        $psi.RedirectStandardOutput = $true
        $psi.RedirectStandardError = $true
        $psi.CreateNoWindow = $true
        $process = [System.Diagnostics.Process]::Start($psi)
        $stdout = $process.StandardOutput.ReadToEnd()
        $stderr = $process.StandardError.ReadToEnd()
        if (-not $process.WaitForExit(5000)) {
            try { $process.Kill() } catch { }
            return ''
        }
        return $stdout + "`n" + $stderr
    } catch {
        return ''
    }
}

function Add-Candidate([string]$Path) {
    if ([string]::IsNullOrWhiteSpace($Path)) { return }
    $full = [System.IO.Path]::GetFullPath($Path.Trim())
    if (-not $candidates.Contains($full)) { $candidates.Add($full) }
}

if ($env:JAVA_HOME) { Add-Candidate $env:JAVA_HOME }

# JDKs already known to PATH (for example a normal JDK bin directory).
foreach ($exe in @('java.exe', 'javac.exe')) {
    foreach ($cmd in @(Get-Command $exe -All -ErrorAction SilentlyContinue)) {
        if ($cmd.Source) {
            $bin = Split-Path -Parent $cmd.Source
            if ((Split-Path -Leaf $bin) -ieq 'bin') {
                Add-Candidate (Split-Path -Parent $bin)
            }
        }
    }
}

# Common JDK installation roots on Windows.
$patterns = @(
    (Join-Path $env:ProgramFiles 'Java\jdk*'),
    (Join-Path $env:ProgramFiles 'Eclipse Adoptium\jdk*'),
    (Join-Path $env:ProgramFiles 'AdoptOpenJDK\jdk*'),
    (Join-Path $env:ProgramFiles 'Microsoft\jdk*'),
    (Join-Path $env:ProgramFiles 'Zulu\zulu*'),
    (Join-Path $env:ProgramFiles 'Amazon Corretto\jdk*'),
    (Join-Path $env:ProgramFiles 'BellSoft\LibericaJDK*'),
    (Join-Path $env:ProgramFiles 'JetBrains\*\jbr'),
    (Join-Path $env:ProgramFiles 'Android\Android Studio\jbr'),
    (Join-Path ${env:ProgramFiles(x86)} 'Java\jdk*'),
    (Join-Path $env:LOCALAPPDATA 'Programs\Eclipse Adoptium\jdk*'),
    (Join-Path $env:USERPROFILE '.jdks\*')
)
foreach ($pattern in $patterns) {
    if (-not $pattern) { continue }
    foreach ($dir in @(Get-ChildItem -Path $pattern -Directory -ErrorAction SilentlyContinue)) {
        Add-Candidate $dir.FullName
    }
}

$best = $null
$bestMajor = 0
$bestPath = ''

foreach ($homeDir in $candidates) {
    $java = Join-Path $homeDir 'bin\java.exe'
    $javac = Join-Path $homeDir 'bin\javac.exe'
    if (-not (Test-Path -LiteralPath $java -PathType Leaf)) { continue }
    if (-not (Test-Path -LiteralPath $javac -PathType Leaf)) { continue }

    $versionText = Get-ToolOutput $java '-version'
    if ($versionText -notmatch 'version "(\d+)(?:\.(\d+))?') { continue }
    $major = [int]$Matches[1]
    if ($major -eq 1 -and $Matches[2]) { $major = [int]$Matches[2] }
    if ($major -lt 17) { continue }

    $javacText = Get-ToolOutput $javac '-version'
    if ($javacText -notmatch 'javac (\d+)') { continue }
    $javacMajor = [int]$Matches[1]
    if ($javacMajor -lt 17) { continue }

    if ($major -gt $bestMajor -or ($major -eq $bestMajor -and ($best -eq $null -or $homeDir -lt $bestPath))) {
        $best = $homeDir
        $bestMajor = $major
        $bestPath = $homeDir
    }
}

if ($null -eq $best) {
    exit 1
}

[Console]::Out.WriteLine($best)
exit 0
