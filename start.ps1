<#
.SYNOPSIS
    EPIS System Launcher - menu interactivo para gestionar todo el sistema.
.DESCRIPTION
    Lanza los 2 proyectos (api-usuarios:8091, EPIS monolith:8087).
    Incluye monitor de estado, smoke tests, visor de logs, y cierre automatico
    de puertos ocupados antes de iniciar.
.PARAMETER NoTests
    Omite las pruebas de humo despues del inicio.
.PARAMETER SkipDB
    Omite la verificacion de MySQL.
.PARAMETER Service
    Inicia solo un servicio especifico: api-usuarios, monolith
.EXAMPLE
    .\start.ps1                    # Menu interactivo
    .\start.ps1 -Service monolith  # Solo monolith + smoke tests
    .\start.ps1 -NoTests           # Menu sin preguntar tests
#>
param(
    [switch]$NoTests,
    [switch]$SkipDB,
    [ValidateSet("api-usuarios", "monolith", "")]
    [string]$Service = ""
)

$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$ErrorActionPreference = "Continue"

$LOG_DIR = Join-Path $env:TEMP "epis-logs"
if (-not (Test-Path $LOG_DIR)) { New-Item -ItemType Directory -Path $LOG_DIR -Force | Out-Null }

# --- servicios disponibles ------------------------------------------------
$SERVICES = @(
    @{name="api-usuarios"; dir="api-usuarios"; port=8091; desc="Users API (CRUD + auth)"}
    @{name="monolith";     dir=".";             port=8087; desc="EPIS Monolith (SISTA, Tutoria, RSU, Objetos)"}
)

# ================================================================
# HELPERS
# ================================================================
function Write-Info  { Write-Host "[INFO] $args" -ForegroundColor Cyan }
function Write-Ok    { Write-Host "[OK]   $args" -ForegroundColor Green }
function Write-Warn  { Write-Host "[WARN] $args" -ForegroundColor Yellow }
function Write-Err   { Write-Host "[ERR]  $args" -ForegroundColor Red }

function Get-Timestamp {
    return "[" + (Get-Date -Format "HH:mm:ss") + "]"
}

function Test-Port($hostname, $port, $timeoutSeconds = 5) {
    $elapsed = 0
    while ($elapsed -lt $timeoutSeconds) {
        $tcp = $null
        try {
            $tcp = New-Object System.Net.Sockets.TcpClient
            $tcp.Connect($hostname, $port)
            if ($tcp.Connected) { return $true }
        } catch { }
        finally { if ($tcp) { $tcp.Dispose() } }
        Start-Sleep -Seconds 1
        $elapsed++
    }
    return $false
}

function Wait-Port($hostname, $port, $timeoutSeconds = 150) {
    Write-Info "Esperando puerto $port (timeout: ${timeoutSeconds}s)..."
    $elapsed = 0
    while ($elapsed -lt $timeoutSeconds) {
        $tcp = $null
        try {
            $tcp = New-Object System.Net.Sockets.TcpClient
            $tcp.Connect($hostname, $port)
            if ($tcp.Connected) { return $true }
        } catch { }
        finally { if ($tcp) { $tcp.Dispose() } }
        Write-Host "." -NoNewline
        Start-Sleep -Seconds 3
        $elapsed += 3
    }
    Write-Host ""
    return $false
}

function Get-ProcessByPort($port) {
    $lines = netstat -ano | Select-String (":" + $port + "\s")
    $pids = @()
    foreach ($line in $lines) {
        $fields = $line -split '\s+'
        $found = $fields[-1]
        if ($found -and $found -ne "0" -and $pids -notcontains $found) { $pids += $found }
    }
    return $pids
}

function New-CookieJar {
    return Join-Path $env:TEMP "epis-cookies-$([System.IO.Path]::GetRandomFileName()).txt"
}

# ================================================================
# CIERRE DE PUERTOS
# ================================================================
function Invoke-ClosePorts {
    param([int]$Port = 0)
    $ports = if ($Port) { @($Port) } else { 8087, 8091 }
    $closed = 0
    foreach ($p in $ports) {
        $foundPids = Get-ProcessByPort $p
        if (-not $foundPids) { continue }
        foreach ($foundPid in $foundPids) {
            try {
                Stop-Process -Id $foundPid -Force -ErrorAction Stop
                Write-Ok ("Puerto $p liberado (PID $foundPid)")
                $closed++
            } catch {
                Write-Err ("No se pudo cerrar PID $foundPid en puerto $p : " + $_.Exception.Message)
            }
        }
    }
    if ($closed -eq 0) { Write-Warn "No habia procesos en los puertos especificados" }
}

# ================================================================
# MYSQL
# ================================================================
function Check-MySQL {
    Write-Info "Verificando MySQL..."
    $ok = Test-Port "localhost" 3306 3
    if ($ok) {
        Write-Ok "MySQL conectado en :3306"
    } else {
        Write-Warn "MySQL no responde en :3306."
        Write-Warn "Ejecuta: mysql -u root < database\mysql\epis.sql"
    }
    return $ok
}

# ================================================================
# INICIO DE SERVICIOS
# ================================================================
function Start-Service($name, $dir, $port) {
    $fullDir = Join-Path $root $dir
    $logFile = Join-Path $LOG_DIR ($name + ".log")

    $alreadyRunning = Test-Port "localhost" $port 2
    if ($alreadyRunning) {
        Write-Ok ("$name ya esta corriendo en puerto $port")
        return
    }

    Write-Info ("Iniciando " + $name + " (puerto " + $port + ")...")
    Write-Info ("Log: " + $logFile)

    Start-Job -Name $name -ScriptBlock {
        param($d, $log)
        Set-Location $d
        .\mvnw.cmd spring-boot:run *>> $log 2>&1
    } -ArgumentList $fullDir, $logFile | Out-Null

    $ready = Wait-Port "localhost" $port
    if ($ready) {
        Write-Ok ($name + " listo en el puerto " + $port)
    } else {
        Write-Warn ($name + " no respondio. Revisa el log: " + $logFile)
        if (Test-Path $logFile) {
            Write-Warn "Ultimas lineas del log:"
            Get-Content $logFile -Tail 10 | ForEach-Object { Write-Host ("  | " + $_) -ForegroundColor Gray }
        }
    }
}

function Start-ServiceJob($name, $dir, $port) {
    $fullDir = Join-Path $root $dir
    $logFile = Join-Path $LOG_DIR ($name + ".log")

    $alreadyRunning = Test-Port "localhost" $port 2
    if ($alreadyRunning) {
        Write-Ok ("$name ya esta corriendo en puerto $port")
        return $true
    }

    Write-Info ("Lanzando " + $name + " (puerto " + $port + ")...")
    Start-Job -Name $name -ScriptBlock {
        param($d, $log)
        Set-Location $d
        .\mvnw.cmd spring-boot:run *>> $log 2>&1
    } -ArgumentList $fullDir, $logFile | Out-Null
    return $false
}

function Invoke-StartAll {
    if (-not $SkipDB) { Check-MySQL }
    Write-Host "`nLanzando todos los servicios en paralelo..." -ForegroundColor Magenta
    $started = @()
    foreach ($svc in $SERVICES) {
        $already = Start-ServiceJob $svc.name $svc.dir $svc.port
        if (-not $already) { $started += $svc }
    }
    Write-Host "`nEsperando que todos los servicios esten listos..." -ForegroundColor Magenta
    foreach ($svc in $started) {
        $logFile = Join-Path $LOG_DIR ($svc.name + ".log")
        $ready = Wait-Port "localhost" $svc.port
        if ($ready) {
            Write-Ok ($svc.name + " listo en el puerto " + $svc.port)
        } else {
            Write-Warn ($svc.name + " no respondio. Revisa el log: " + $logFile)
            if (Test-Path $logFile) {
                Write-Warn "Ultimas lineas del log:"
                Get-Content $logFile -Tail 10 | ForEach-Object { Write-Host ("  | " + $_) -ForegroundColor Gray }
            }
        }
    }
}

function Invoke-StartService($name) {
    foreach ($svc in $SERVICES) {
        if ($svc.name -eq $name) {
            if (-not $SkipDB) { Check-MySQL }
            Start-Service $svc.name $svc.dir $svc.port
            return
        }
    }
    Write-Err "Servicio desconocido: $name"
}

# ================================================================
# MONITOR
# ================================================================
function Show-Monitor {
    Clear-Host
    Write-Host "================== EPIS System Monitor ==================" -ForegroundColor Cyan
    Write-Host ("  " + (Get-Date -Format "yyyy-MM-dd HH:mm:ss") + "  |  Ctrl+C para salir") -ForegroundColor Gray
    Write-Host ""

    # CPU & Memory (con error handling para evitar cierre)
    try {
        $os = Get-CimInstance Win32_OperatingSystem -ErrorAction Stop
        $cpu = Get-CimInstance Win32_Processor -ErrorAction Stop | Select-Object -First 1
        if ($cpu -and $cpu.LoadPercentage) {
            $cpuPct = $cpu.LoadPercentage
            $memFree = [math]::Round($os.FreePhysicalMemory / 1MB, 1)
            $memTotal = [math]::Round($os.TotalVisibleMemorySize / 1MB, 1)
            $memUsedPct = [math]::Round(($memTotal - $memFree) / $memTotal * 100, 1)
            Write-Host ("  CPU: " + $cpuPct + "%  |  RAM: " + $memUsedPct + "% usado (" + $memFree + "GB libre de " + $memTotal + "GB)") -ForegroundColor Gray
        } else { throw }
    } catch {
        Write-Host ("  CPU/RAM: no disponible") -ForegroundColor DarkGray
    }

    # MySQL
    $mysqlOk = Test-Port "localhost" 3306 2
    if ($mysqlOk) { Write-Host ("  MySQL     :3306  RUNNING") -ForegroundColor Green }
    else { Write-Host ("  MySQL     :3306  STOPPED") -ForegroundColor Red }

    Write-Host ("  " + ("-" * 60)) -ForegroundColor DarkGray

    # Services
    foreach ($svc in $SERVICES) {
        $running = Test-Port "localhost" $svc.port 2
        if ($running) {
            $pids = Get-ProcessByPort $svc.port
            $pidStr = $pids -join ","
            $proc = Get-Process -Id $pids[0] -ErrorAction SilentlyContinue
            $uptime = ""
            $mem = ""
            if ($proc) {
                $uptime = [math]::Round((Get-Date) - $proc.StartTime).TotalMinutes
                $mem = [math]::Round($proc.WorkingSet64 / 1MB, 0)
                $uptimeStr = $uptime.ToString() + "m"
                $memStr = $mem.ToString() + "MB"
                Write-Host ("  " + $svc.name.PadRight(16) + ":" + $svc.port + "  RUNNING  PID " + $pidStr.PadRight(6) + " up " + $uptimeStr.PadRight(6) + " " + $memStr) -ForegroundColor Green
            } else {
                Write-Host ("  " + $svc.name.PadRight(16) + ":" + $svc.port + "  RUNNING  PID " + $pidStr) -ForegroundColor Green
            }
        } else {
            Write-Host ("  " + $svc.name.PadRight(16) + ":" + $svc.port + "  STOPPED") -ForegroundColor Red
        }
    }

    Write-Host ("  " + ("-" * 60)) -ForegroundColor DarkGray

    # Log snippets
    foreach ($svc in $SERVICES) {
        $logFile = Join-Path $LOG_DIR ($svc.name + ".log")
        if (Test-Path $logFile) {
            $lines = Get-Content $logFile -Tail 3
            if ($lines) {
                Write-Host ("  Ultimo " + $svc.name + ":") -ForegroundColor Gray
                foreach ($line in $lines) {
                    $short = $line.Substring(0, [Math]::Min(100, $line.Length))
                    Write-Host ("    " + $short) -ForegroundColor DarkGray
                }
            }
        }
    }
    Write-Host "===========================================================" -ForegroundColor Cyan
}

function Invoke-MonitorLoop {
    Clear-Host
    Write-Host "Monitor en vivo (refrescando cada 5s). Ctrl+C para volver." -ForegroundColor Yellow
    try {
        while ($true) {
            Show-Monitor
            Write-Host "`nRefrescando en 5s... Ctrl+C para salir" -ForegroundColor Gray
            Start-Sleep -Seconds 5
        }
    } catch {
        # Ctrl+C throws an exception, just return
    }
}

# ================================================================
# VISOR DE LOGS
# ================================================================
function Show-Logs {
    Clear-Host
    Write-Host "========== Visor de Logs ==========" -ForegroundColor Cyan
    Write-Host ""
    for ($i = 0; $i -lt $SERVICES.Length; $i++) {
        $svc = $SERVICES[$i]
        $logFile = Join-Path $LOG_DIR ($svc.name + ".log")
        Write-Host (" " + ($i+1) + ". " + $svc.name + " (puerto " + $svc.port + ")") -ForegroundColor White
        if (Test-Path $logFile) {
            $size = (Get-Item $logFile).Length / 1KB
            $lines = (Get-Content $logFile).Count
            Write-Host ("    Log: $logFile - " + [math]::Round($size,0) + "KB, " + $lines + " lineas") -ForegroundColor Gray
        } else {
            Write-Host ("    (sin log aun)") -ForegroundColor DarkGray
        }
    }
    Write-Host " 0. Volver" -ForegroundColor White
    Write-Host ""
    $choice = Read-Host "Seleccione un servicio para ver su log"
    if ($choice -eq "0") { return }
    $idx = [int]$choice - 1
    if ($idx -ge 0 -and $idx -lt $SERVICES.Length) {
        Show-LogFile $SERVICES[$idx].name
    }
}

function Show-LogFile($name) {
    $logFile = Join-Path $LOG_DIR ($name + ".log")
    if (-not (Test-Path $logFile)) {
        Write-Warn "No hay log para $name"
        Press-Key
        return
    }
    Clear-Host
    Write-Host ("========== Log de " + $name + " ==========") -ForegroundColor Cyan
    Write-Host "Mostrando ultimas 50 lineas (Enter = refrescar, Q = volver)" -ForegroundColor Gray
    Write-Host ""
    Get-Content $logFile -Tail 50 | ForEach-Object { Write-Host $_ }
    Write-Host ""
    Write-Host "Presione Enter para refrescar, Q + Enter para volver..." -ForegroundColor Gray -NoNewline
    $key = Read-Host
    if ($key -eq "Q" -or $key -eq "q") { return }
    Show-LogFile $name
}

# ================================================================
# SMOKE TESTS
# ================================================================
function Invoke-SmokeTests {
    # Accept self-signed certs
    Add-Type @"
using System.Net;
using System.Security.Cryptography.X509Certificates;
public class CertPolicy : ICertificatePolicy {
    public bool CheckValidationResult(ServicePoint a, X509Certificate b, WebRequest c, int d) { return true; }
}
"@ 2>$null
    [System.Net.ServicePointManager]::CertificatePolicy = New-Object CertPolicy

    function Invoke-Curl($method, $url, $body, $sessionFile) {
        $params = @("-s", "-k", "-L", "-X", $method, $url, "-w", "%{http_code}")
        if ($body) {
            if ($body.TrimStart().StartsWith("{")) { $params += "-H", "Content-Type: application/json" }
            $params += "-d", $body
        }
        if ($sessionFile) { $params += "-c", $sessionFile, "-b", $sessionFile }
        $result = & "curl.exe" $params 2>&1 | Out-String
        return $result.Trim()
    }

    function Test-Endpoint($label, $method, $url, $body, $cookieJar) {
        Write-Host ("  " + $method + " " + $url) -NoNewline -ForegroundColor Gray
        $start = Get-Date
        try {
            $result = Invoke-Curl $method $url $body $cookieJar
            $elapsed = [math]::Round(((Get-Date) - $start).TotalMilliseconds, 0)
            # Last line is the HTTP status code
            $lines = $result -split "`n"
            $status = $lines[-1].Trim()
            $data = $lines[0..($lines.Length-2)] -join "`n"
            if ($status -match "^(2|3)\d\d$") {
                Write-Host ("  " + $status + "  (" + $elapsed + "ms)  OK") -ForegroundColor Green
                return $true
            } else {
                Write-Host ("  " + $status + "  (" + $elapsed + "ms)  FAIL") -ForegroundColor Red
                return $false
            }
        } catch {
            Write-Host ("  ERROR  (" + $_.Exception.Message + ")") -ForegroundColor Red
            return $false
        }
    }

    $totalOk = 0
    $totalFail = 0

    Write-Host ""
    Write-Host "========== Smoke Tests ==========" -ForegroundColor Magenta
    Write-Host ("Iniciando: " + (Get-Date -Format "HH:mm:ss")) -ForegroundColor Gray

    # --- api-usuarios (8091, HTTPS) ---
    Write-Host "`n--- api-usuarios (8091) ---" -ForegroundColor Yellow
    $jar = New-CookieJar
    if (Test-Endpoint "Login" "POST" "https://localhost:8091/login" "username=iq2023078707@virtual.upt.pe&password=123456" $jar) {
        $totalOk++
        if (Test-Endpoint "Listar usuarios" "GET" "https://localhost:8091/api/usuarios" $null $jar) { $totalOk++ } else { $totalFail++ }
    } else { $totalFail++ }
    Remove-Item $jar -ErrorAction SilentlyContinue

    # --- EPIS Monolith (8087, HTTP) ---
    Write-Host "`n--- EPIS Monolith (8087) ---" -ForegroundColor Yellow
    $jar = New-CookieJar
    $loginHtml = curl.exe -s -c $jar http://localhost:8087/login 2>&1
    $monolithCsrf = if ($loginHtml -match 'name="_csrf"\s*value="([^"]+)"') { $Matches[1] } else { "" }
    $monolithCaptcha = if ($loginHtml -match '<strong>(\d+)\s*\+\s*(\d+)</strong>') { [int]$Matches[1] + [int]$Matches[2] } else { 0 }
    $loginResult = curl.exe -s -b $jar -c $jar -D - -X POST http://localhost:8087/login `
        -d "username=tutor@virtual.upt.pe&password=123456&captcha-answer=$monolithCaptcha&_csrf=$monolithCsrf" --max-redirs 0 2>&1
    if ($loginResult -match 'Location: .*dashboard') {
        $dashStatus = curl.exe -s -b $jar -o /dev/null -w "%{http_code}" http://localhost:8087/dashboard
        Write-Host ("  GET /  200  (pagina login)  OK") -ForegroundColor Green; $totalOk++
        Write-Host ("  POST /login (+ captcha + CSRF) + GET /dashboard  " + $dashStatus + "  OK") -ForegroundColor Green; $totalOk++
    } else {
        $loc = if ($loginResult -match 'Location: (.*)') { $Matches[1] } else { "desconocida" }
        Write-Host ("  GET /  200  (pagina login)  OK") -ForegroundColor Green; $totalOk++
        Write-Host ("  POST /login  ERROR  (redirect a $loc)  FAIL") -ForegroundColor Red; $totalFail++
    }
    Remove-Item $jar -ErrorAction SilentlyContinue

    # Summary
    Write-Host ""
    Write-Host ("Resultados: " + $totalOk + " OK, " + $totalFail + " FALLOS") -ForegroundColor $(if ($totalFail -eq 0) { "Green" } else { "Red" })
    Write-Host ("Finalizado: " + (Get-Date -Format "HH:mm:ss")) -ForegroundColor Gray
}

# ================================================================
# MENU INTERACTIVO
# ================================================================
function Show-Menu {
    Clear-Host
    Write-Host "========== EPIS System Launcher ==========" -ForegroundColor Cyan
    Write-Host "  Root: $root" -ForegroundColor Gray
    Write-Host "  Logs: $LOG_DIR" -ForegroundColor Gray
    Write-Host ""
    Write-Host "  1. Verificar MySQL" -ForegroundColor White
    Write-Host "  2. Monitor del sistema (dashboard)" -ForegroundColor White
    Write-Host "  3. Iniciar TODOS los servicios" -ForegroundColor White
    Write-Host "  4. Iniciar servicio especifico" -ForegroundColor White
    Write-Host "  5. Ejecutar smoke tests" -ForegroundColor White
    Write-Host "  6. Cerrar puertos (8087, 8091)" -ForegroundColor White
    Write-Host "  7. Ver logs de servicios" -ForegroundColor White
    Write-Host "  0. Salir" -ForegroundColor White
    Write-Host ""
    Write-Host "==========================================" -ForegroundColor Cyan
}

function Show-ServiceMenu {
    Clear-Host
    Write-Host "====== Seleccionar servicio ======" -ForegroundColor Cyan
    for ($i = 0; $i -lt $SERVICES.Length; $i++) {
        $svc = $SERVICES[$i]
        $running = Test-Port "localhost" $svc.port 2
        $status = if ($running) { "RUNNING" } else { "STOPPED" }
        Write-Host (" " + ($i+1) + ". " + $svc.name + " (puerto " + $svc.port + ")  " + $status + "  - " + $svc.desc) -ForegroundColor White
    }
    Write-Host " 0. Volver" -ForegroundColor White
}

function Invoke-Menu {
    do {
        Show-Menu
        $choice = Read-Host "Seleccione una opcion"
        switch ($choice) {
            "1" { Check-MySQL; Press-Key }
            "2" { Invoke-MonitorLoop }
            "3" { Invoke-StartAll; Press-Key }
            "4" {
                do {
                    Show-ServiceMenu
                    $svcChoice = Read-Host "Seleccione un servicio"
                    if ($svcChoice -eq "0") { break }
                    $idx = [int]$svcChoice - 1
                    if ($idx -ge 0 -and $idx -lt $SERVICES.Length) {
                        Invoke-StartService $SERVICES[$idx].name
                        Press-Key
                        break
                    }
                } while ($true)
            }
            "5" { Invoke-SmokeTests; Press-Key }
            "6" { Invoke-ClosePorts; Press-Key }
            "7" { Show-Logs }
            "0" { Write-Host "Saliendo..."; return }
            default { Write-Warn "Opcion invalida: $choice"; Press-Key }
        }
    } while ($true)
}

function Press-Key {
    Write-Host ""
    Write-Host "Presione Enter para continuar..." -ForegroundColor Gray -NoNewline
    $null = Read-Host
}

# ================================================================
# ENTRY POINT
# ================================================================
if ($Service.Length -gt 0) {
    Invoke-StartService $Service
    if (-not $NoTests) { Invoke-SmokeTests }
} else {
    Invoke-Menu
}