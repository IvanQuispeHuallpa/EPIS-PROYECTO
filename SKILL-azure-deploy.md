# Azure App Service Deploy — Skill (Multi-proyecto / Multi-BD)

Despliega cualquier proyecto web (Spring Boot, Node.js, etc.) a Azure App Service, creando también la base de datos si es necesario.

---

## Comportamiento general

1. Preguntar al usuario lo que no pueda detectar automáticamente
2. Adaptarse al SO (Windows, Linux, Mac)
3. Adaptarse al tipo de proyecto (Maven, Gradle, npm, etc.)
4. Adaptarse al tipo de BD (SQL Server, MySQL, PostgreSQL, H2, etc.)
5. No asumir nada preinstalado

---

## Paso 1: Verificar / Instalar Azure CLI

Preguntar al usuario: *"¿Tienes Azure CLI instalado?"*

### Si dice que sí:

```powershell
# Verificar versión
az version 2>$null
if (-not $?) {
    Write-Output "Azure CLI no encontrado. ¿Quieres instalarlo? (s/n)"
    # Si dice s → instalar
}
```

### Si dice que no o no se encuentra:

**Windows:**
```powershell
$msiUrl = "https://aka.ms/installazurecliwindows"
$msiPath = "$env:TEMP\azure-cli.msi"
Write-Output "Descargando Azure CLI..."
Invoke-WebRequest -Uri $msiUrl -OutFile $msiPath
Write-Output "Instalando Azure CLI (esto puede tomar unos minutos)..."
Start-Process msiexec.exe -Wait -ArgumentList "/I $msiPath /quiet"
$env:Path = [System.Environment]::GetEnvironmentVariable("Path", "Machine") + ";" + [System.Environment]::GetEnvironmentVariable("Path", "User")
az --version
```

**Linux (apt):**
```bash
curl -sL https://aka.ms/InstallAzureCLIDeb | sudo bash
```

**Mac (homebrew):**
```bash
brew update && brew install azure-cli
```

---

## Paso 2: Login en Azure

```powershell
$account = az account show --query name -o tsv 2>$null
if (-not $account) {
    Write-Output "Necesitas iniciar sesión en Azure."
    Write-Output "¿Quieres que abra el navegador para login? (s/n)"
    # Si s:
    az login
    # Si n:
    Write-Output "Ejecuta manualmente: az login"
    # Pausar y esperar
}
```

Si hay múltiples subscripciones, mostrar tabla y preguntar cuál usar:
```powershell
az account list --query "[].{Name:name, Id:id}" -o table
# Preguntar: "¿Qué subscripción quieres usar? (ID)"
# az account set --subscription "<id>"
```

---

## Paso 3: Analizar el proyecto

Leer archivos clave del proyecto para detectar:

| Archivo a buscar | Qué detecta |
|-----------------|-------------|
| `pom.xml` + `mvnw` / `mvnw.cmd` | Maven / Java / Spring Boot |
| `build.gradle` + `gradlew` / `gradlew.bat` | Gradle / Java |
| `package.json` | Node.js / npm |
| `requirements.txt` o `Pipfile` | Python |
| `web.config` o `index.html` | Static site |
| `application.properties` / `application.yml` | DB, puerto, perfil |
| `Dockerfile` | Contenedor personalizado |
| `.gitignore` | Para saber qué excluir |

Preguntar al usuario si no se puede detectar automáticamente:
- *"¿Qué tipo de proyecto es? (Java Spring Boot, Node.js, Python, Static, Otro)"*
- *"¿Qué build tool usas? (Maven, Gradle, npm, pip, Otro)"*

### Para Java / Spring Boot (Maven):

```powershell
# Leer java.version
Select-String -Pattern "<java\.version>" pom.xml
# Leer DB driver
Select-String -Pattern "spring.datasource.driver-class-name|spring.datasource.url|spring.jpa.properties.hibernate.dialect|spring.datasource.hikari" src\main\resources\application.properties
# Leer puerto
Select-String -Pattern "server.port" src\main\resources\application.properties
```

### Para Java / Spring Boot (Gradle):

```powershell
# Leer sourceCompatibility / JavaVersion
Select-String -Pattern "sourceCompatibility|JavaVersion" build.gradle
# Leer DB config
Select-String -Pattern "datasource|jdbc|r2dbc" src/main/resources/application.yml
```

### Para Node.js:

```powershell
# Leer package.json para start script y versión de Node
$pkg = Get-Content package.json | ConvertFrom-Json
Write-Output "Node: $($pkg.engines.node), Start: $($pkg.scripts.start)"
```

---

## Paso 4: Detectar base de datos

Buscar en los archivos de configuración:

```powershell
$dbDriver = Select-String -Pattern "driver-class-name|jdbc:|r2dbc:|mysql|postgresql|sqlserver|h2|mariadb" `
    -Path "src/main/resources/application.properties" -ErrorAction SilentlyContinue

if (-not $dbDriver) {
    $dbDriver = Select-String -Pattern "spring\.datasource\.url|spring\.r2dbc\.url|datasource:" `
        -Path "src/main/resources/application.yml" -ErrorAction SilentlyContinue
}
```

Detectar tipo de BD:

| Patrón en URL | BD detectada |
|--------------|-------------|
| `sqlserver` | SQL Server |
| `mysql` | MySQL |
| `postgresql` | PostgreSQL |
| `h2` | H2 (embebida, no necesita Azure) |
| `mariadb` | MariaDB |
| `oracle` | Oracle |

**Preguntar al usuario:**
- *"Tu proyecto usa [BD detectada]. ¿Quieres crear una base de datos en Azure o usar una existente?"*
  - Crear nueva → ir a Paso 7
  - Usar existente → preguntar credenciales
  - No necesita BD / usa H2 → saltar configuración BD

---

## Paso 5: Preparar el proyecto para producción

### 5a. Verificar que las credenciales NO estén hardcodeadas

Buscar patrones peligrosos:
```powershell
$hardcoded = Select-String -Pattern "jdbc:mysql://localhost|jdbc:postgresql://localhost|jdbc:sqlserver://localhost" `
    "src/main/resources/application.properties" -ErrorAction SilentlyContinue
if ($hardcoded) {
    Write-Output "⚠️ Hay URLs con localhost hardcodeadas. Debes cambiarlas a variables de entorno."
    Write-Output "Reemplaza por ejemplo:"
    Write-Output "  spring.datasource.url=\${DATABASE_URL}"
    Write-Output "  spring.datasource.username=\${DB_USER}"
    Write-Output "  spring.datasource.password=\${DB_PASSWORD}"
    # Preguntar si quiere que lo haga automáticamente
}
```

### 5b. Verificar puerto

```powershell
# Buscar server.port
$port = Select-String -Pattern "server\.port" "src/main/resources/application.properties" -ErrorAction SilentlyContinue
if (-not $port) {
    Write-Output "No se encontró server.port. ¿Quieres agregar? (s/n)"
    Write-Output "Azure usa puerto 8080 por defecto para Java."
    # Si s: agregar server.port=\${PORT:8080}
}
```

### 5c. Crear application-azure.properties (si no existe)

Si el proyecto usa Spring Boot y no tiene perfil azure:
```properties
# Contenido sugerido:
spring.datasource.url=${DATABASE_URL}
spring.datasource.username=${DB_USER}
spring.datasource.password=${DB_PASSWORD}
server.port=${PORT:8080}
spring.jpa.show-sql=false
spring.jpa.open-in-view=false
```

### 5d. Para Node.js — verificar start script

```powershell
$pkg = Get-Content package.json | ConvertFrom-Json
if (-not $pkg.scripts.start -or $pkg.scripts.start -eq "") {
    Write-Output "No hay script 'start' en package.json. Azure lo necesita para arrancar."
    # Preguntar: "¿Qué comando debe ejecutar Azure? (ej: node app.js, npm start)"
}
```

### 5e. Buscar archivos sensibles en el repo

```powershell
# Buscar archivos de credenciales que no deberían subirse
$sensitive = @(".env", ".env.local", "supabase.txt", "credentials.json", "*.pem", "application-local.properties")
foreach ($f in $sensitive) {
    if (Test-Path $f) {
        Write-Output "⚠️ Archivo sensible encontrado: $f"
        Write-Output "   Verifica que esté en .gitignore o que no contenga secretos."
    }
}
```

---

## Paso 6: Build del proyecto

Según el tipo detectado:

### Maven:
```powershell
# Preguntar: "¿Ejecutar tests? (s/n)"
# Si s:
./mvnw.cmd clean package
# Si n:
./mvnw.cmd clean package -DskipTests
```
Si no hay `mvnw.cmd` / `mvnw`, preguntar si tienen Maven instalado o intentar `mvn`.

### Gradle:
```powershell
# Si Windows:
.\gradlew.bat clean build
# Si Linux/Mac:
./gradlew clean build
```

### Node.js:
```powershell
npm install
npm run build   # si existe script build
npm run start   # verificar que arranca
```

### Python:
```powershell
pip install -r requirements.txt
```

---

## Paso 7: Crear recursos en Azure

### 7a. Preguntar al usuario

```
=== CONFIGURACIÓN DE RECURSOS AZURE ===

No encontré recursos Azure existentes. Necesito algunos datos:

1. Nombre de la aplicación (ej: mi-app-123):
   [user input]

2. Región (default: eastus):
   Opciones: eastus, westus2, mexicocentral, brazilsouth, westeurope, southeastasia
   [user input]

3. Plan de servicio (default: B2 para producción, B1 para pruebas):
   B1 - 1 core, 1.75 GB RAM (dev/pruebas)
   B2 - 2 cores, 3.5 GB RAM (producción pequeña)
   S1 - 1 core, 1.75 GB RAM (producción con SLA)
   P1V2 - 1 core, 3.5 GB RAM (producción grande)
   [user input]

4. ¿Sistema operativo? (default: Linux):
   Linux (más barato)
   Windows (más caro, necesario para .NET)
   [user input]

5. ¿Runtime?
   Para Java: JAVA:17-java17, JAVA:21-java21, etc.
   Para Node: NODE:18-lts, NODE:20-lts, etc.
   Para Python: PYTHON:3.11, etc.
   Para .NET: DOTNETCORE:8.0, etc.
   [user input]
```

### 7b. Crear Resource Group y App Service

```powershell
# Resource Group
az group create --name "<nombre>-rg" --location "<region>"

# App Service Plan
az appservice plan create --name "<nombre>-plan" --resource-group "<nombre>-rg" `
    --sku "<pricing>" --is-linux

# Web App
az webapp create --resource-group "<nombre>-rg" --plan "<nombre>-plan" `
    --name "<nombre>" --runtime "<runtime>" --startup-file ""

# HTTPS obligatorio
az webapp update --resource-group "<nombre>-rg" --name "<nombre>" --https-only true
```

### 7c. Crear base de datos en Azure (si aplica)

Preguntar: *"¿Quieres crear una base de datos en Azure? (s/n)"*

#### Si la BD detectada es SQL Server → Azure SQL Database:

```powershell
# Preguntar nombre del servidor y BD
# Servidor: <appname>-sql (ej: mi-app-sql)
# BD: <appname>-db (ej: mi-app-db)

# Crear servidor SQL
az sql server create --resource-group "<nombre>-rg" --name "<nombre>-sql" `
    --location "<region>" --admin-user "<admin>" --admin-password "<password>"

# Crear base de datos (S0 es el tier más barato)
az sql db create --resource-group "<nombre>-rg" --server "<nombre>-sql" `
    --name "<nombre>-db" --service-objective S0

# Firewall: permitir servicios de Azure
az sql server firewall-rule create --resource-group "<nombre>-rg" `
    --server "<nombre>-sql" --name AllowAzureServices `
    --start-ip-address 0.0.0.0 --end-ip-address 0.0.0.0

# Preguntar: "¿Quieres agregar tu IP actual para acceso local? (s/n)"
if ($resp -eq "s") {
    $myIp = (Invoke-WebRequest -Uri "https://api.ipify.org" -UseBasicParsing).Content
    az sql server firewall-rule create --resource-group "<nombre>-rg" `
        --server "<nombre>-sql" --name "MyIP" `
        --start-ip-address $myIp --end-ip-address $myIp
}

# Mostrar URL de conexión
Write-Output "=== CADENA DE CONEXIÓN ==="
Write-Output "jdbc:sqlserver://<nombre>-sql.database.windows.net:1433;"
Write-Output "  database=<nombre>-db;encrypt=true;"
Write-Output "  trustServerCertificate=false;loginTimeout=30;"
Write-Output "Usuario: <admin>@<nombre>-sql"
Write-Output "Contraseña: (la que ingresaste)"
```

#### Si la BD es MySQL → Azure Database for MySQL Flexible Server:

```powershell
# Crear servidor MySQL Flexible
az mysql flexible-server create --resource-group "<nombre>-rg" --name "<nombre>-mysql" `
    --location "<region>" --admin-user "<admin>" --admin-password "<password>" `
    --sku-name Standard_B1ms --tier Burstable --public-access 0.0.0.0

# Crear base de datos
az mysql flexible-server db create --resource-group "<nombre>-rg" `
    --server-name "<nombre>-mysql" --database-name "<nombre>-db"

# Mostrar URL
Write-Output "=== CADENA DE CONEXIÓN MYSQL ==="
Write-Output "jdbc:mysql://<nombre>-mysql.mysql.database.azure.com:3306/<nombre>-db"
Write-Output "  ?useSSL=true&requireSSL=true"
Write-Output "Usuario: <admin>"
Write-Output "Contraseña: (la que ingresaste)"
```

#### Si la BD es PostgreSQL → Azure Database for PostgreSQL Flexible Server:

```powershell
# Crear servidor PostgreSQL Flexible
az postgres flexible-server create --resource-group "<nombre>-rg" `
    --name "<nombre>-postgres" --location "<region>" `
    --admin-user "<admin>" --admin-password "<password>" `
    --sku-name Standard_B1ms --tier Burstable --public-access 0.0.0.0

# Crear base de datos
az postgres flexible-server db create --resource-group "<nombre>-rg" `
    --server-name "<nombre>-postgres" --database-name "<nombre>-db"

# Mostrar URL
Write-Output "=== CADENA DE CONEXIÓN POSTGRESQL ==="
Write-Output "jdbc:postgresql://<nombre>-postgres.postgres.database.azure.com:5432/<nombre>-db"
Write-Output "  ?sslmode=require"
Write-Output "Usuario: <admin>"
Write-Output "Contraseña: (la que ingresaste)"
```

---

## Paso 8: Configurar App Settings

Según la BD detectada, preguntar y configurar:

```powershell
$settings = @()

# Siempre agregar perfil activo
$settings += "SPRING_PROFILES_ACTIVE=azure"

# Config según tipo de BD
if ($dbType -eq "sqlserver") {
    $settings += "DATABASE_URL=<url_jdbc_sqlserver>"
    $settings += "DB_USER=<usuario>@<servidor>"
    $settings += "DB_PASSWORD=<password>"
} elseif ($dbType -eq "mysql") {
    $settings += "DATABASE_URL=jdbc:mysql://<servidor>.mysql.database.azure.com:3306/<bd>?useSSL=true&requireSSL=true"
    $settings += "DB_USER=<usuario>"
    $settings += "DB_PASSWORD=<password>"
} elseif ($dbType -eq "postgresql") {
    $settings += "DATABASE_URL=jdbc:postgresql://<servidor>.postgres.database.azure.com:5432/<bd>?sslmode=require"
    $settings += "DB_USER=<usuario>"
    $settings += "DB_PASSWORD=<password>"
}

# SMTP (preguntar si aplica)
$smtp = Read-Host "¿Tu app envía correos? (s/n)"
if ($smtp -eq "s") {
    $settings += "SMTP_HOST=smtp.gmail.com"
    $settings += "SMTP_PORT=587"
    $settings += "SMTP_USERNAME=<correo>"
    $settings += "SMTP_PASSWORD=<contraseña_de_aplicación>"
    $settings += "MAIL_FROM=noreply@tudominio.pe"
}

# Aplicar settings
az webapp config appsettings set --resource-group "<nombre>-rg" `
    --name "<nombre>" --settings $settings
```

**⚠️ Seguridad:** Nunca mostrar en pantalla ni loguear los valores de contraseñas.

---

## Paso 9: Deploy

### Opción A — az webapp deploy (recomendada):

```powershell
# Para Java JAR:
az webapp deploy --resource-group "<rg>" --name "<app>" `
    --src-path "target/<artifact>.jar" --type jar

# Para Java WAR:
az webapp deploy --resource-group "<rg>" --name "<app>" `
    --src-path "target/<artifact>.war" --type war

# Para Node.js / estático / zip en general:
az webapp deploy --resource-group "<rg>" --name "<app>" `
    --src-path "." --type zip
```

### Opción B — Maven plugin (si está configurado):

```powershell
./mvnw.cmd azure-webapp:deploy
```

### Opción C — Zip deploy:

```powershell
az webapp deployment source config-zip --resource-group "<rg>" `
    --name "<app>" --src-path "target/<artifact>.jar"
```

---

## Paso 10: Ejecutar scripts SQL (si aplica)

Preguntar: *"¿Tienes scripts SQL para inicializar la BD? (s/n)"*

Si sí, buscar en el proyecto:
```powershell
$scripts = Get-ChildItem -Recurse -Filter "*.sql" | Where-Object { $_.Name -match "schema|data|init|setup" }
```

Para SQL Server (usando `sqlcmd` o Azure Portal Query Editor):
```powershell
# Verificar si sqlcmd está disponible
$sqlcmd = Get-Command sqlcmd -ErrorAction SilentlyContinue
if ($sqlcmd) {
    sqlcmd -S "<servidor>.database.windows.net" -d "<bd>" -U "<usuario>" -P "<password>" -i "database/sqlserver/schema.sql"
} else {
    Write-Output "sqlcmd no encontrado. Puedes ejecutar los scripts desde:"
    Write-Output "  Azure Portal → SQL Database → Query Editor"
}
```

Para MySQL:
```powershell
# Verificar si mysql CLI está disponible
$mysql = Get-Command mysql -ErrorAction SilentlyContinue
if ($mysql) {
    mysql -h "<servidor>.mysql.database.azure.com" -u "<usuario>" -p"<password>" "<bd>" < "database/mysql/schema.sql"
}
```

---

## Paso 11: Restart y verificar

```powershell
# Esperar a que el deploy termine (10-60s)
Start-Sleep 15

# Restart
az webapp restart --resource-group "<rg>" --name "<app>"

# Esperar startup
Start-Sleep 20

# Verificar
$url = "https://<app>.azurewebsites.net"
Write-Output "Verificando: $url"

try {
    $r = Invoke-WebRequest -Uri "$url/login" -UseBasicParsing -TimeoutSec 30
    Write-Output "✅ HTTP $($r.StatusCode) OK"
} catch {
    # Intentar con la raíz
    try {
        $r = Invoke-WebRequest -Uri "$url/" -UseBasicParsing -TimeoutSec 30
        Write-Output "✅ HTTP $($r.StatusCode) OK (en /)"
    } catch {
        Write-Output "❌ Error: $($_.Exception.Message)"
        Write-Output "Revisa logs con: az webapp log tail --resource-group <rg> --name <app>"
    }
}
```

Si falla, ofrecer ayuda:
```powershell
# Ver logs
az webapp log tail --resource-group <rg> --name <app>

# Ver configuración
az webapp config appsettings list --resource-group <rg> --name <app> -o table

# Ver estado
az webapp show --resource-group <rg> --name <app> --query "{state:state, url:defaultHostName}"
```

---

## Paso 12: Post-deployment checklist

```
[ ] App responde HTTP 200
[ ] Login funciona (si aplica)
[ ] BD conectada (verificar una consulta)
[ ] Tablas/colecciones existen
[ ] Estilos/CSS/JS cargan sin 404
[ ] No hay secretos en los logs
[ ] HTTPS redirige correctamente
[ ] Las rutas de la API funcionan
```

---

## Troubleshooting por tipo de proyecto

### Spring Boot (Java)

| Problema | Causa posible | Solución |
|----------|--------------|----------|
| HTTP 502 | App crasheó al iniciar | `az webapp log tail` y buscar `ERROR` o `Exception` |
| HTTP 500 | BD no conecta | Verificar `DATABASE_URL`, `DB_USER`, `DB_PASSWORD` |
| "Driver not found" | Falta dependencia JDBC | Agregar al `pom.xml` el driver correspondiente |
| Puerto incorrecto | Azure espera 8080 | Configurar `server.port=${PORT:8080}` |

### Node.js

| Problema | Causa posible | Solución |
|----------|--------------|----------|
| HTTP 502 | No hay start script | Verificar `package.json` → `scripts.start` |
| "Cannot find module" | Faltan dependencias | Ejecutar `npm install` en build local |
| Puerto incorrecto | Azure asigna `process.env.PORT` | Usar `process.env.PORT || 3000` |

### Base de datos

| Problema | Causa posible | Solución |
|----------|--------------|----------|
| "Connection refused" | Firewall bloquea | Agregar firewall rule para Azure Services |
| "SSL required" | SSL no configurado | Agregar `?useSSL=true&requireSSL=true` (MySQL) o `sslmode=require` (PostgreSQL) |
| "Login failed" | Credenciales incorrectas | Verificar usuario y password en App Settings |

---

## Rollback

```powershell
# Si el deploy nuevo falló, subir el JAR anterior
# (guardar el último JAR que funcionaba como backup)
az webapp deploy --resource-group <rg> --name <app> `
    --src-path "target/EPIS-1.0.0.jar.backup" --type jar

# O desde el deployment anterior
az webapp deployment source config-zip --resource-group <rg> `
    --name <app> --src-path "backup.zip"
```

---

## Preguntas que la skill hace al usuario

Resumen de todas las preguntas que puede hacer:

| # | Pregunta | Cuándo |
|---|----------|--------|
| 1 | ¿Tienes Azure CLI instalado? | Siempre al inicio |
| 2 | ¿Quieres instalar Azure CLI? | Si no está instalado |
| 3 | Debes iniciar sesión: ¿abro navegador? | Si no hay sesión activa |
| 4 | ¿Qué subscripción usar? | Si hay varias |
| 5 | ¿Qué tipo de proyecto? | Si no detecta automáticamente |
| 6 | ¿Qué build tool usas? | Si no detecta |
| 7 | ¿Ejecutar tests? | Antes del build |
| 8 | BD: ¿crear nueva, usar existente, o ninguna? | Según BD detectada |
| 9 | ¿Nombre de la app? | Si crea recursos nuevos |
| 10 | ¿Región? | Si crea recursos nuevos |
| 11 | ¿Pricing tier? | Si crea recursos nuevos |
| 12 | ¿SO? (Linux/Windows) | Si crea recursos nuevos |
| 13 | ¿Runtime? | Si crea recursos nuevos |
| 14 | Credenciales de BD (usuario, password) | Si aplica |
| 15 | ¿Agregar tu IP al firewall? | Si crea BD |
| 16 | ¿Tu app envía correos? | Siempre |
| 17 | Credenciales SMTP | Si aplica |
| 18 | ¿Tienes scripts SQL? | Si aplica |

---

## Ejemplos de uso

### Escenario 1: Spring Boot + SQL Server (como EPIS)

```
Usuario: "Sube mi proyecto a Azure"
Agent: ¿Azure CLI instalado? → Sí
       ¿Login? → Sí (sesión activa)
       Detecta: pom.xml, mvnw.cmd, Java 17, SQL Server via DATABASE_URL
       ¿Tests? → No
       BUILD SUCCESS
       Recursos: ya existen (spring-boot-epis-iq...)
       App Settings: ya configuradas
       Deploy → RuntimeSuccessful
       Verify → HTTP 200
```

### Escenario 2: Spring Boot + MySQL (proyecto nuevo)

```
Usuario: "Sube mi proyecto a Azure"
Agent: ¿Azure CLI instalado? → Sí
       ¿Login? → No → abre navegador
       Detecta: pom.xml, mvnw.cmd, Java 21, MySQL
       ¿Tests? → Sí → BUILD SUCCESS
       Recursos: no existen
       ¿Nombre? → mi-app-123
       ¿Región? → eastus
       ¿Pricing? → B2
       Creando Resource Group, Plan, Web App...
       BD detectada: MySQL
       ¿Crear BD en Azure? → Sí
       Usuario DB: admin → Password: ****
       Creando Azure MySQL Flexible Server...
       Configurando App Settings...
       Deploy → RuntimeSuccessful
       Verify → HTTP 200
```

### Escenario 3: Node.js + PostgreSQL

```
Usuario: "Sube mi API a Azure"
Agent: ¿Azure CLI instalado? → No → ¿Instalar? → Sí
       Detecta: package.json, Node 20, PostgreSQL
       ¿Start script? → node index.js
       npm install → OK
       Recursos: no existen
       Creando Azure Postgres Flexible Server...
       Deploy → OK
       Verify → HTTP 200
```
