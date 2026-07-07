param(
    [int]$Puerto,
    [switch]$Force
)

function Liberar-Puerto {
    param([int]$Port, [string]$Label = "")

    $linea = netstat -ano | Select-String ":$Port\s"
    if (-not $linea) {
        Write-Host "No hay nada escuchando en el puerto $Port$Label." -ForegroundColor Yellow
        return
    }

    $procPid = ($linea -split '\s+')[-1]
    $proc = Get-Process -Id $procPid -ErrorAction SilentlyContinue
    if ($proc) { $nombre = $proc.ProcessName } else { $nombre = "PID $procPid" }

    Write-Host "Puerto $Port$Label -> $nombre (PID $procPid)" -ForegroundColor Cyan

    if (-not $Force) {
        $r = Read-Host "Matar este proceso? (S/N)"
        if ($r -ne 'S' -and $r -ne 's') {
            Write-Host "Cancelado." -ForegroundColor Gray
            return
        }
    }

    Stop-Process -Id $procPid -Force
    Write-Host "Proceso $nombre (PID $procPid) terminado." -ForegroundColor Green
}

function Liberar-PuertosEPIS {
    $ports = @(8087, 8088, 8089, 8091)
    $labels = @{8087="EPIS Monolith"; 8088="objetos-microservice"; 8089="api-rest"; 8091="api-usuarios"}
    foreach ($p in $ports) {
        Liberar-Puerto -Port $p -Label " ($($labels[$p]))"
    }
}

function Menu {
    Clear-Host
    Write-Host "===== LIBERADOR DE PUERTOS =====" -ForegroundColor White
    Write-Host "1. Liberar todos los puertos EPIS (8087-8091)" -ForegroundColor Cyan
    Write-Host "2. Liberar puerto 3306 (MySQL)" -ForegroundColor Cyan
    Write-Host "3. Puerto personalizado" -ForegroundColor Cyan
    Write-Host "4. Ver puertos en uso" -ForegroundColor Cyan
    Write-Host "5. Salir" -ForegroundColor Cyan
    Write-Host ""
    $op = Read-Host "Elegi una opcion"
    return $op
}

# Modo directo: .\liberar-puerto.ps1 8087
if ($Puerto -gt 0) {
    Liberar-Puerto -Port $Puerto
    exit
}

do {
    $opcion = Menu
    switch ($opcion) {
        '1' { Liberar-PuertosEPIS; pause }
        '2' { Liberar-Puerto -Port 3306 -Label " (MySQL)"; pause }
        '3' {
            $p = Read-Host "Numero de puerto"
            if ($p -match '^\d+$') { Liberar-Puerto -Port ([int]$p) }
            else { Write-Host "Numero invalido." -ForegroundColor Red }
            pause
        }
        '4' {
            Write-Host "`nPuertos con LISTEN activo:" -ForegroundColor Yellow
            netstat -ano | Select-String "LISTEN"
            pause
        }
    }
} while ($opcion -ne '5')
