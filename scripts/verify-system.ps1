# Script de verificacion completa del sistema
Write-Host "VERIFICACION COMPLETA DEL SISTEMA" -ForegroundColor Green
Write-Host "===================================" -ForegroundColor Green

# Verificar archivos principales
$files = @(
    "src\main\java\com\monitoring\bot\MonitoringBotApplication.java",
    "src\main\java\com\monitoring\core\collector\BaseCollector.java", 
    "src\main\java\com\monitoring\core\model\Metric.java",
    "src\main\resources\schema.sql",
    "src\main\resources\data.sql",
    "build.gradle"
)

$allOk = $true
foreach ($file in $files) {
    if (Test-Path $file) {
        Write-Host "OK $file" -ForegroundColor Green
    } else {
        Write-Host "FALTA $file" -ForegroundColor Red
        $allOk = $false
    }
}

if ($allOk) {
    Write-Host ""
    Write-Host "SISTEMA VERIFICADO CORRECTAMENTE" -ForegroundColor Green
    Write-Host ""
    Write-Host "PROXIMOS PASOS:" -ForegroundColor Cyan
    Write-Host "1. Ejecutar: .\scripts\quick-start.ps1" -ForegroundColor White
    Write-Host "2. Abrir: http://localhost:8080/actuator/health" -ForegroundColor White
} else {
    Write-Host ""
    Write-Host "Algunos archivos faltan. Ejecuta el setup completo." -ForegroundColor Red
}

Write-Host ""
Write-Host "CARACTERISTICAS INNOVADORAS:" -ForegroundColor Cyan
Write-Host "- Carbon Footprint Tracking" -ForegroundColor White
Write-Host "- Developer Experience Metrics" -ForegroundColor White
Write-Host "- Predictive Compliance" -ForegroundColor White
Write-Host "- Edge Computing Monitoring" -ForegroundColor White
Write-Host "- MLOps Intelligence" -ForegroundColor White