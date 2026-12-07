param(
    [ValidateSet("paper", "folia")]
    [string]$Platform = "paper",
    [string]$McVersion = "1.21.11",
    [string]$PluginJar = "",
    [int]$TimeoutSeconds = 180
)

$ErrorActionPreference = "Stop"
$UserAgent = "FirstJoinRTP-SmokeTest/2.0.0 (https://github.com/naf-studio/firstjoinrtp-plugin)"

if ([string]::IsNullOrWhiteSpace($PluginJar)) {
    $candidate = Get-ChildItem -Path "target" -Filter "FirstJoinRTP-*.jar" -File -ErrorAction SilentlyContinue |
        Where-Object { $_.Name -notlike "original-*" } |
        Select-Object -First 1
    if ($null -eq $candidate) {
        throw "Plugin jar not found under target/. Build the project first with .\mvnw.cmd clean package."
    }
    $PluginJar = $candidate.FullName
}

if (-not (Test-Path -Path $PluginJar -PathType Leaf)) {
    throw "Plugin jar does not exist: $PluginJar"
}

$workDir = Join-Path ([System.IO.Path]::GetTempPath()) ("firstjoinrtp-smoke-" + $Platform + "-" + [Guid]::NewGuid().ToString("N"))
New-Item -ItemType Directory -Path (Join-Path $workDir "plugins") -Force | Out-Null

try {
    Copy-Item -Path $PluginJar -Destination (Join-Path $workDir "plugins") -Force
    Set-Content -Path (Join-Path $workDir "eula.txt") -Value "eula=true" -Encoding Ascii
    Set-Content -Path (Join-Path $workDir "server.properties") -Value @"
online-mode=false
level-type=minecraft\:flat
generate-structures=false
spawn-protection=0
max-players=5
view-distance=4
simulation-distance=4
server-port=0
"@ -Encoding Ascii

    $apiUrl = "https://fill.papermc.io/v3/projects/$Platform/versions/$McVersion/builds/latest"
    Write-Host "Querying PaperMC Fill v3 API for $Platform $McVersion..."
    $headers = @{ "User-Agent" = $UserAgent }
    $build = Invoke-RestMethod -Uri $apiUrl -Headers $headers
    $downloadUrl = $build.downloads.'server:default'.url
    if ([string]::IsNullOrWhiteSpace($downloadUrl)) {
        throw "Failed to resolve server download URL from $apiUrl."
    }

    $serverJar = Join-Path $workDir "server.jar"
    Write-Host "Downloading $downloadUrl..."
    Invoke-WebRequest -Uri $downloadUrl -Headers $headers -OutFile $serverJar

    $psi = New-Object System.Diagnostics.ProcessStartInfo
    $psi.FileName = "java"
    $psi.Arguments = "-Xms512M -Xmx1G -jar `"$serverJar`" --nogui"
    $psi.WorkingDirectory = $workDir
    $psi.UseShellExecute = $false
    $psi.RedirectStandardInput = $true
    $psi.RedirectStandardOutput = $true
    $psi.RedirectStandardError = $true

    Write-Host "Starting headless $Platform $McVersion server..."
    $proc = New-Object System.Diagnostics.Process
    $proc.StartInfo = $psi
    [void]$proc.Start()

    $logBuilder = New-Object System.Text.StringBuilder
    $ready = $false
    $stopwatch = [System.Diagnostics.Stopwatch]::StartNew()

    $stdoutTask = $proc.StandardOutput.ReadLineAsync()
    while (-not $proc.HasExited) {
        if ($stdoutTask.Wait(500)) {
            $line = $stdoutTask.Result
            if ($null -ne $line) {
                [void]$logBuilder.AppendLine($line)
                if ($line -match "Done \(") {
                    $ready = $true
                    break
                }
                $stdoutTask = $proc.StandardOutput.ReadLineAsync()
            } else {
                break
            }
        }
        if ($stopwatch.Elapsed.TotalSeconds -ge $TimeoutSeconds) {
            $proc.Kill()
            throw "Server did not finish starting within ${TimeoutSeconds}s.`n$($logBuilder.ToString())"
        }
    }

    if (-not $ready) {
        $errText = $proc.StandardError.ReadToEnd()
        throw "Server exited before finishing startup.`n$($logBuilder.ToString())`n$errText"
    }

    Write-Host "Server ready. Executing 'firstjoinrtp version' and stopping..."
    $proc.StandardInput.WriteLine("firstjoinrtp version")
    $proc.StandardInput.Flush()
    Start-Sleep -Seconds 3
    $proc.StandardInput.WriteLine("stop")
    $proc.StandardInput.Flush()

    while (-not $proc.HasExited -and $stopwatch.Elapsed.TotalSeconds -lt ($TimeoutSeconds + 30)) {
        if ($stdoutTask.Wait(500)) {
            $line = $stdoutTask.Result
            if ($null -ne $line) {
                [void]$logBuilder.AppendLine($line)
                $stdoutTask = $proc.StandardOutput.ReadLineAsync()
            } else {
                break
            }
        }
    }

    if (-not $proc.HasExited) {
        $proc.Kill()
        $proc.WaitForExit(5000) | Out-Null
    }
    if ($null -ne $stdoutTask) {
        if ($stdoutTask.Wait(3000) -and $null -ne $stdoutTask.Result) {
            [void]$logBuilder.AppendLine($stdoutTask.Result)
        }
    }
    while ($null -ne ($tailLine = $proc.StandardOutput.ReadLine())) {
        [void]$logBuilder.AppendLine($tailLine)
    }
    $stderrOut = $proc.StandardError.ReadToEnd()
    if ($stderrOut) {
        [void]$logBuilder.AppendLine($stderrOut)
    }

    $rawLogs = $logBuilder.ToString()
    $logs = [System.Text.RegularExpressions.Regex]::Replace($rawLogs, "\x1B\[[0-9;]*[A-Za-z]", "")
    if ($logs -notmatch "FirstJoinRTP v\d+\.\d+\.\d+ enabled") {
        throw "Expected FirstJoinRTP enable log message was not found.`n$logs"
    }
    if ($logs -notmatch "\[FirstJoinRTP\] FirstJoinRTP v\d+\.\d+\.\d+") {
        throw "Expected '/firstjoinrtp version' output was not found.`n$logs"
    }
    if ($logs -match "Error occurred while enabling FirstJoinRTP|Could not load 'plugins/FirstJoinRTP") {
        throw "Plugin load or enable error detected in server logs.`n$logs"
    }

    Write-Host "Smoke test passed for $Platform $McVersion."
} finally {
    if (Test-Path -Path $workDir) {
        Remove-Item -Path $workDir -Recurse -Force -ErrorAction SilentlyContinue
    }
}
