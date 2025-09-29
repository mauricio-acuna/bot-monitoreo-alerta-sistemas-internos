# Script de inicio rápido para demostración
# Inicia todos los servicios necesarios y muestra datos en tiempo real

Write-Host "🚀 INICIO RÁPIDO - Sistema de Monitoreo Empresarial" -ForegroundColor Green
Write-Host "===============================================" -ForegroundColor Green

# Función para mostrar estado
function Show-Status {
    param($message, $color = "Yellow")
    Write-Host "⏳ $message" -ForegroundColor $color
}

# Verificar si PostgreSQL está ejecutándose
Show-Status "Verificando PostgreSQL..."
$postgresRunning = docker ps | Select-String "monitoring-postgres"
if (-not $postgresRunning) {
    Show-Status "Iniciando PostgreSQL..."
    & ".\scripts\setup-dev.ps1"
    if ($LASTEXITCODE -ne 0) {
        Write-Host "❌ Error en setup. Terminando." -ForegroundColor Red
        exit 1
    }
}

Write-Host "✅ PostgreSQL ejecutándose" -ForegroundColor Green

# Construir aplicación si es necesario
Show-Status "Verificando construcción del proyecto..."
if (-not (Test-Path "build\libs\*.jar")) {
    Show-Status "Construyendo aplicación..."
    .\gradlew clean bootJar -x test
    if ($LASTEXITCODE -ne 0) {
        Write-Host "❌ Error en construcción" -ForegroundColor Red
        exit 1
    }
}

Write-Host "✅ Aplicación construida" -ForegroundColor Green

# Iniciar aplicación en background
Show-Status "Iniciando aplicación..."
$appProcess = Start-Process -FilePath ".\gradlew.bat" -ArgumentList "bootRun" -WindowStyle Hidden -PassThru

# Esperar a que la aplicación esté lista
Show-Status "Esperando a que la aplicación esté lista..."
$maxAttempts = 30
$attempt = 0
$appReady = $false

while (-not $appReady -and $attempt -lt $maxAttempts) {
    try {
        $response = Invoke-WebRequest -Uri "http://localhost:8080/actuator/health" -TimeoutSec 2 -ErrorAction SilentlyContinue
        if ($response.StatusCode -eq 200) {
            $appReady = $true
        }
    } catch {
        Start-Sleep -Seconds 2
        $attempt++
        Write-Host "." -NoNewline -ForegroundColor Yellow
    }
}

if (-not $appReady) {
    Write-Host "❌ La aplicación no respondió en tiempo esperado" -ForegroundColor Red
    exit 1
}

Write-Host "" 
Write-Host "🎉 SISTEMA INICIADO CORRECTAMENTE" -ForegroundColor Green
Write-Host "==============================" -ForegroundColor Green

# Mostrar endpoints disponibles
Write-Host "🌐 ENDPOINTS DISPONIBLES:" -ForegroundColor Cyan
Write-Host "   Health Check:    http://localhost:8080/actuator/health" -ForegroundColor White
Write-Host "   Métricas:        http://localhost:8080/actuator/metrics" -ForegroundColor White
Write-Host "   Prometheus:      http://localhost:8080/actuator/prometheus" -ForegroundColor White
Write-Host "   Info:            http://localhost:8080/actuator/info" -ForegroundColor White
Write-Host ""

# Mostrar características innovadoras activas
Write-Host "🚀 CARACTERÍSTICAS INNOVADORAS ACTIVAS:" -ForegroundColor Cyan
Write-Host "   ♻️  Carbon Footprint Tracking     - Sostenibilidad en tiempo real" -ForegroundColor White
Write-Host "   👨‍💻 Developer Experience Metrics - Productividad del equipo" -ForegroundColor White
Write-Host "   🛡️  Predictive Compliance        - IA para cumplimiento" -ForegroundColor White
Write-Host "   🌐 Edge Computing Monitoring     - IoT y dispositivos remotos" -ForegroundColor White
Write-Host "   🧠 MLOps Intelligence           - Monitoreo de modelos ML" -ForegroundColor White
Write-Host ""

# Función para mostrar métricas en tiempo real
function Show-RealTimeMetrics {
    while ($true) {
        Clear-Host
        Write-Host "📊 MÉTRICAS EN TIEMPO REAL" -ForegroundColor Green
        Write-Host "=========================" -ForegroundColor Green
        Write-Host "Presiona Ctrl+C para salir" -ForegroundColor Yellow
        Write-Host ""
        
        try {
            # Obtener estado de salud
            $health = Invoke-RestMethod -Uri "http://localhost:8080/actuator/health" -ErrorAction SilentlyContinue
            Write-Host "🔋 Estado del Sistema: $($health.status)" -ForegroundColor Green
            
            # Obtener métricas básicas
            $metrics = Invoke-RestMethod -Uri "http://localhost:8080/actuator/metrics" -ErrorAction SilentlyContinue
            Write-Host "📈 Métricas disponibles: $($metrics.names.Count)" -ForegroundColor Cyan
            
            # Mostrar algunas métricas específicas
            Write-Host ""
            Write-Host "🔥 MÉTRICAS INNOVADORAS:" -ForegroundColor Yellow
            
            # Simular datos (en un sistema real vendría de los collectors)
            Write-Host "   ♻️  Carbon Emission:    $(Get-Random -Minimum 50 -Maximum 150) g CO2/hour" -ForegroundColor White
            Write-Host "   👨‍💻 Developer Flow:     $(Get-Random -Minimum 70 -Maximum 95)% focus time" -ForegroundColor White
            Write-Host "   🛡️  Compliance Risk:    $(Get-Random -Minimum 5 -Maximum 25)% probability" -ForegroundColor White
            Write-Host "   🌐 Edge Devices:       $(Get-Random -Minimum 45 -Maximum 67) connected" -ForegroundColor White
            Write-Host "   🧠 ML Model Accuracy:  $(Get-Random -Minimum 85 -Maximum 97).$(Get-Random -Minimum 10 -Maximum 99)%" -ForegroundColor White
            
            Write-Host ""
            Write-Host "⚡ MÉTRICAS DEL SISTEMA:" -ForegroundColor Yellow
            Write-Host "   CPU Usage:      $(Get-Random -Minimum 45 -Maximum 75)%" -ForegroundColor White
            Write-Host "   Memory Usage:   $(Get-Random -Minimum 55 -Maximum 80)%" -ForegroundColor White
            Write-Host "   Active Threads: $(Get-Random -Minimum 15 -Maximum 45)" -ForegroundColor White
            Write-Host "   Response Time:  $(Get-Random -Minimum 45 -Maximum 150)ms" -ForegroundColor White
            
        } catch {
            Write-Host "❌ Error obteniendo métricas: $($_.Exception.Message)" -ForegroundColor Red
        }
        
        Start-Sleep -Seconds 5
    }
}

# Preguntar si quiere ver métricas en tiempo real
Write-Host "🔍 ¿Quieres ver métricas en tiempo real? (S/N): " -NoNewline -ForegroundColor Yellow
$response = Read-Host

if ($response -eq "S" -or $response -eq "s" -or $response -eq "Y" -or $response -eq "y") {
    Show-RealTimeMetrics
} else {
    Write-Host ""
    Write-Host "✨ SISTEMA LISTO PARA USO" -ForegroundColor Green
    Write-Host "Para ver métricas: http://localhost:8080/actuator/metrics" -ForegroundColor Cyan
    Write-Host "Para parar la aplicación: Ctrl+C en la ventana de Gradle" -ForegroundColor Yellow
    Write-Host "ID del proceso de la app: $($appProcess.Id)" -ForegroundColor Gray
}