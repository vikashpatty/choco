@echo off
REM Crypto-Pipeline Quick Start Script for Windows
REM This script sets up and runs the entire crypto-pipeline

echo.
echo ====================================
echo Crypto-Pipeline Quick Start (Windows)
echo ====================================
echo.

REM Step 1: Check Java
echo [1/5] Checking Java...
java -version >nul 2>&1
if errorlevel 1 (
    echo [ERROR] Java not found. Please install JDK 17+
    exit /b 1
)
echo [OK] Java found
echo.

REM Step 2: Check Maven
echo [2/5] Checking Maven...
mvn -version >nul 2>&1
if errorlevel 1 (
    echo [ERROR] Maven not found. Please install Maven 3.8.1+
    exit /b 1
)
echo [OK] Maven found
echo.

REM Step 3: Check services
echo [3/5] Checking Kafka and MongoDB...

REM Try to connect to Kafka
for /f "delims=" %%A in ('powershell -Command "Test-NetConnection -ComputerName localhost -Port 9092 -WarningAction SilentlyContinue | Select-Object -ExpandProperty TcpTestSucceeded"') do set KAFKA_RUNNING=%%A

REM Try to connect to MongoDB
for /f "delims=" %%A in ('powershell -Command "Test-NetConnection -ComputerName localhost -Port 27017 -WarningAction SilentlyContinue | Select-Object -ExpandProperty TcpTestSucceeded"') do set MONGO_RUNNING=%%A

if not "%KAFKA_RUNNING%"=="True" (
    echo [WARNING] Kafka not running on localhost:9092
    echo Please start Kafka before running this script
    echo.
    echo To start Kafka locally, run in PowerShell as Admin:
    echo   docker run -d -p 9092:9092 confluentinc/cp-kafka:7.5.0
    exit /b 1
)
echo [OK] Kafka is running

if not "%MONGO_RUNNING%"=="True" (
    echo [WARNING] MongoDB not running on localhost:27017
    echo Please start MongoDB before running this script
    echo.
    echo To start MongoDB locally, run:
    echo   docker run -d -p 27017:27017 mongo:7.0
    exit /b 1
)
echo [OK] MongoDB is running
echo.

REM Step 4: Check OpenAI API Key
echo [4/5] Checking OpenAI API Key...
if defined OPENAI_API_KEY (
    echo [OK] OPENAI_API_KEY is set
    set LLM_ENABLED=true
) else (
    echo [WARNING] OPENAI_API_KEY not set
    echo LLM sentiment analysis will be disabled
    set LLM_ENABLED=false
    echo.
    echo To enable LLM, set the environment variable:
    echo   [Environment]::SetEnvironmentVariable("OPENAI_API_KEY", "sk-...", "User")
)
echo.

REM Step 5: Build
echo [5/5] Building project...
cd crypto-pipeline
call mvn clean package -DskipTests -q
if errorlevel 1 (
    echo [ERROR] Build failed
    exit /b 1
)
echo [OK] Build successful
echo.

REM Step 6: Run
echo ====================================
echo Starting Application...
echo ====================================
echo.
echo Application will run at: http://localhost:8080
echo Press Ctrl+C to stop
echo.

if "%LLM_ENABLED%"=="true" (
    call mvn spring-boot:run -Dspring-boot.run.arguments="--app.llm.enabled=true"
) else (
    call mvn spring-boot:run -Dspring-boot.run.arguments="--app.llm.enabled=false"
)

pause
