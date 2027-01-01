# smtc_bridge.ps1
# ----------------------------------------------------------------------------
# Bagel Client -> Spotify bridge for Windows.
#
# Uses the Windows Runtime (WinRT) SystemMediaTransportControls (SMTC) API to
# poll the active Spotify media session and emit one JSON line per poll to
# stdout. Each line is a compact JSON object of the form:
#
#   {"title":"...","artist":"...","posMs":12345,"durMs":180000,
#    "playing":true,"artVersion":7,"artPath":"C:\\...\\bagel-spotify-art.png"}
#
# The Java side (SpotifyService) spawns this script via powershell.exe and
# reads stdout line-by-line. Album art (when available) is written to the
# file at artPath. artVersion is a per-track hash so the Java side can
# detect when the album art changes (avoids re-uploading the same image
# every poll).
#
# The script is bundled as a resource at:
#   /assets/bagel-client/spotify/smtc_bridge.ps1
# and extracted to a temp file at runtime by SpotifyService.
#
# Notes:
#   - Requires Windows 10+ (WinRT SMTC was added in 1809).
#   - PowerShell needs STA apartment state for WinRT async operations.
#   - Album art is written atomically: PS1 writes to a .tmp sibling, then
#     renames to the final path. This prevents the Java side from reading
#     a partially-written file (race condition between PS1 write and Java
#     NativeImage.read).
#
# Debug logging:
#   Diagnostic lines are emitted to stderr (NOT stdout) so they don't
#     pollute the JSON stream. They use the prefix "[Spotify] " so the
#     Java side can recognize them. Diagnostic lines are only emitted
#     on state changes (session found/lost, thumbnail found, album art
#     written) — never on every poll.
# ----------------------------------------------------------------------------

$ErrorActionPreference = 'SilentlyContinue'

# WinRT SMTC requires STA.
[Threading.Thread]::CurrentThread.CurrentApartmentState = 'STA'

# Try to load the WinRT SMTC type. If unavailable (older Windows or PS Core
# without WinRT support), emit a single error JSON and exit.
$managerType = $null
try {
    $managerType = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]
} catch {
    $managerType = $null
}

if ($managerType -eq $null) {
    $obj = [PSCustomObject]@{
        title = ""
        artist = ""
        posMs = 0
        durMs = 0
        playing = $false
        artVersion = 0
        artPath = ""
        error = "SMTC_UNAVAILABLE"
    }
    Write-Output ($obj | ConvertTo-Json -Compress)
    exit 1
}

# Stable path used by the Java side. PS1 writes to the .tmp sibling first,
# then renames — atomic on the same filesystem.
$artPath = Join-Path $env:TEMP 'bagel-spotify-art.png'
$artTmpPath = Join-Path $env:TEMP 'bagel-spotify-art.png.tmp'
$lastArtHash = 0

# State tracking for change-detection logs. These persist across poll
# iterations so we only log on transitions (not every 1s poll).
$prevSessionFound = $false
$prevThumbFound = $false
$prevTitle = ""

function Write-BagelLog {
    # Writes a diagnostic line to stderr (NOT stdout). The Java side reads
    # stdout line-by-line as JSON, so we must keep diagnostic output off
    # stdout. Stderr is captured separately (SpotifyService uses
    # redirectErrorStream=false).
    param([string]$Message)
    [Console]::Error.WriteLine("[Spotify] " + $Message)
}

while ($true) {
    $title = ""
    $artist = ""
    $posMs = 0
    $durMs = 0
    $playing = $false
    $artVersion = $lastArtHash
    $sessionFound = $false
    $thumbFound = $false

    try {
        $mgr = $managerType::RequestAsync().GetResults()
        $sessions = $mgr.GetSessions()
        $session = $null
        foreach ($s in $sessions) {
            $id = $s.SourceAppUserModelId
            if ($id -ne $null -and ($id -match 'Spotify' -or $id -like '*Spotify*')) {
                $session = $s
                break
            }
        }
        if ($session -ne $null) {
            $sessionFound = $true
            # State-change log: "session found" — only when transitioning
            # from no-session to session-found.
            if (-not $prevSessionFound) {
                Write-BagelLog "session found"
            }
            $props = $session.TryGetMediaPropertiesAsync().GetResults()
            $title = $props.Title
            $artist = $props.Artist
            $info = $session.GetPlaybackInfo()
            $playing = ($info.PlaybackStatus -eq 'Playing')
            try {
                $tl = $session.GetTimelineProperties()
                $posMs = [int]$tl.Position.TotalMilliseconds
                $durMs = [int]$tl.EndTime.TotalMilliseconds
            } catch {}
            $thumb = $props.Thumbnail
            if ($thumb -ne $null) {
                $thumbFound = $true
                # State-change log: "thumbnail found".
                if (-not $prevThumbFound) {
                    Write-BagelLog "thumbnail found"
                }
                $hashStr = "$title|$artist"
                $hash = $hashStr.GetHashCode()
                if ($hash -ne $lastArtHash) {
                    # Only update artVersion AFTER the file is successfully written.
                    # Previously, artVersion was set BEFORE the try block — if the
                    # thumbnail read failed, Java saw a non-zero artVersion but no
                    # file existed at artPath, so the album cover never loaded.
                    try {
                        $stream = $thumb.OpenReadAsync().GetResults()
                        $size = [int]$stream.Size
                        if ($size -gt 0) {
                            $reader = New-Object System.IO.BinaryReader($stream.AsStream())
                            $bytes = $reader.ReadBytes($size)
                            $reader.Close()
                            # Atomic write: write to .tmp, then rename.
                            [System.IO.File]::WriteAllBytes($artTmpPath, $bytes)
                            if (Test-Path $artPath) {
                                Remove-Item $artPath -Force
                            }
                            Rename-Item -Path $artTmpPath -NewName (Split-Path $artPath -Leaf) -Force
                            Write-BagelLog "album art written to temp file ($size bytes)"
                            # Only update artVersion + lastArtHash AFTER successful write
                            $lastArtHash = $hash
                            $artVersion = $hash
                        }
                    } catch {
                        Write-BagelLog "album art read failed: $_"
                    }
                }
            }
        }
    } catch {}

    # State-change logs: session lost (transition from session to no-session).
    # Spotify was closed or moved to a non-SMTC source.
    if ($prevSessionFound -and -not $sessionFound) {
        Write-BagelLog "session lost"
        # Reset thumbnail state so the next session finds thumbnail afresh.
        $prevThumbFound = $false
        $prevTitle = ""
    }
    # State-change log: thumbnail lost (session still alive but thumb gone —
    # e.g. ad breaks).
    if ($prevThumbFound -and -not $thumbFound -and $sessionFound) {
        Write-BagelLog "thumbnail lost"
    }
    $prevSessionFound = $sessionFound
    $prevThumbFound = $thumbFound
    $prevTitle = $title

    $obj = [PSCustomObject]@{
        title = $title
        artist = $artist
        posMs = $posMs
        durMs = $durMs
        playing = $playing
        artVersion = $artVersion
        artPath = $artPath
    }
    Write-Output ($obj | ConvertTo-Json -Compress)
    Start-Sleep -Milliseconds 1000
}
