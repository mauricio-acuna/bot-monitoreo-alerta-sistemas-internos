# Script de configuración del entorno de desarrollo
# PowerShell script para Windows

Write-Host "🚀 Configurando entorno de desarrollo para Sistema de Monitoreo" -ForegroundColor Green

# Verificar requisitos
Write-Host "📋 Verificando requisitos..." -ForegroundColor Yellow

# Java 17
if (Get-Command java -ErrorAction SilentlyContinue) {
    $javaVersion = java -version 2>&1 | Select-String "version" | ForEach-Object { $_.Line }
    Write-Host "✅ Java encontrado: $javaVersion" -ForegroundColor Green
} else {
    Write-Host "❌ Java no encontrado. Instala Java 17+" -ForegroundColor Red
    exit 1
}

# Docker
if (Get-Command docker -ErrorAction SilentlyContinue) {
    Write-Host "✅ Docker encontrado" -ForegroundColor Green
} else {
    Write-Host "❌ Docker no encontrado. Instala Docker Desktop" -ForegroundColor Red
    exit 1
}

# PostgreSQL vía Docker
Write-Host "🐳 Iniciando PostgreSQL con Docker..." -ForegroundColor Yellow

# Parar contenedor existente si existe
docker stop monitoring-postgres 2>$null
docker rm monitoring-postgres 2>$null

# Crear directorio para datos
$dataDir = Join-Path $PWD "data\postgres"
New-Item -ItemType Directory -Force -Path $dataDir | Out-Null

# Iniciar PostgreSQL
docker run -d `
  --name monitoring-postgres `
  -e POSTGRES_DB=monitoring_system `
  -e POSTGRES_USER=monitoring_user `
  -e POSTGRES_PASSWORD=monitoring_password_2024! `
  -p 5432:5432 `
  -v "${dataDir}:/var/lib/postgresql/data" `
  postgres:15

if ($LASTEXITCODE -eq 0) {
    Write-Host "✅ PostgreSQL iniciado correctamente" -ForegroundColor Green
} else {
    Write-Host "❌ Error iniciando PostgreSQL" -ForegroundColor Red
    exit 1
}

# Esperar a que PostgreSQL esté listo
Write-Host "⏳ Esperando a que PostgreSQL esté listo..." -ForegroundColor Yellow
Start-Sleep -Seconds 10

# Inicializar base de datos
Write-Host "📊 Inicializando esquema de base de datos..." -ForegroundColor Yellow

# Verificar si psql está disponible o usar docker exec
if (Get-Command psql -ErrorAction SilentlyContinue) {
    psql -h localhost -U monitoring_user -d monitoring_system -f "src\main\resources\schema.sql"
    psql -h localhost -U monitoring_user -d monitoring_system -f "src\main\resources\data.sql"
} else {
    # Usar docker exec si psql no está instalado localmente
    docker exec -i monitoring-postgres psql -U monitoring_user -d monitoring_system < "src\main\resources\schema.sql"
    docker exec -i monitoring-postgres psql -U monitoring_user -d monitoring_system < "src\main\resources\data.sql"
}

Write-Host "✅ Base de datos configurada" -ForegroundColor Green

# Construir proyecto
Write-Host "🔨 Construyendo proyecto..." -ForegroundColor Yellow
.\gradlew clean build -x test

if ($LASTEXITCODE -eq 0) {
    Write-Host "✅ Proyecto construido exitosamente" -ForegroundColor Green
} else {
    Write-Host "❌ Error en construcción del proyecto" -ForegroundColor Red
    exit 1
}

# Ejecutar tests
Write-Host "🧪 Ejecutando tests..." -ForegroundColor Yellow
.\gradlew test

if ($LASTEXITCODE -eq 0) {
    Write-Host "✅ Tests ejecutados exitosamente" -ForegroundColor Green
} else {
    Write-Host "⚠️ Algunos tests fallaron, pero el entorno está configurado" -ForegroundColor Yellow
}

# Mostrar información de conexión
Write-Host "" 
Write-Host "🎉 ENTORNO DE DESARROLLO CONFIGURADO" -ForegroundColor Green
Write-Host "=================================" -ForegroundColor Green
Write-Host "📊 Base de datos PostgreSQL:" -ForegroundColor Cyan
Write-Host "   Host: localhost" -ForegroundColor White
Write-Host "   Puerto: 5432" -ForegroundColor White
Write-Host "   Base de datos: monitoring_system" -ForegroundColor White
Write-Host "   Usuario: monitoring_user" -ForegroundColor White
Write-Host "   Password: monitoring_password_2024!" -ForegroundColor White
Write-Host "" 
Write-Host "🚀 Para iniciar la aplicación:" -ForegroundColor Cyan
Write-Host "   .\gradlew bootRun" -ForegroundColor White
Write-Host "" 
Write-Host "🌐 La aplicación estará disponible en:" -ForegroundColor Cyan
Write-Host "   http://localhost:8080" -ForegroundColor White
Write-Host "   http://localhost:8080/actuator/health" -ForegroundColor White
Write-Host "" 
Write-Host "📈 Características innovadoras activas:" -ForegroundColor Cyan
Write-Host "   ♻️  Carbon Footprint Tracking" -ForegroundColor White
Write-Host "   👨‍💻 Developer Experience Metrics" -ForegroundColor White
Write-Host "   🤖 Predictive Compliance" -ForegroundColor White
Write-Host "   🌐 Edge Computing Monitoring" -ForegroundColor White
Write-Host "   🧠 MLOps Intelligence" -ForegroundColor White
Write-Host "" 