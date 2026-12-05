# Creates an EventPulse shortcut on the current user's Desktop.
# The shortcut launches the signed, bundled javaw.exe so Windows
# Application Control / Smart App Control does not block it.
$root = $PSScriptRoot
$shell = New-Object -ComObject WScript.Shell
$desktop = [Environment]::GetFolderPath('Desktop')
$link = $shell.CreateShortcut((Join-Path $desktop 'EventPulse.lnk'))
$link.TargetPath = Join-Path $root 'runtime\bin\javaw.exe'
$link.Arguments = '-cp "' + (Join-Path $root 'app\EventPulse.jar') + ';' + (Join-Path $root 'app\lib') + '\*" com.eventpulse.Main'
$link.WorkingDirectory = $root
$link.IconLocation = Join-Path $root 'eventpulse.ico'
$link.Description = 'EventPulse - Smart College Event Coordinator'
$link.Save()
Write-Host 'Created the EventPulse shortcut on your Desktop.'
