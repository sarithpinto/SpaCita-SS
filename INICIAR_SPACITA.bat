@echo off
title SpaCita - servidor (no cierres esta ventana)
cd /d "%~dp0"

rem ---- Java instalado en el portatil ----
if exist "C:\Program Files\Java\jdk-26.0.2\bin\java.exe" set "JAVA_HOME=C:\Program Files\Java\jdk-26.0.2"
if defined JAVA_HOME set "PATH=%JAVA_HOME%\bin;%PATH%"

rem ---- Maven (se descarga solo la primera vez) ----
set "MVN_HOME=%USERPROFILE%\.m2\apache-maven-3.9.11"
if not exist "%MVN_HOME%\bin\mvn.cmd" (
  echo Descargando Maven, espera un momento...
  if not exist "%USERPROFILE%\.m2" mkdir "%USERPROFILE%\.m2"
  powershell -NoProfile -ExecutionPolicy Bypass -Command "$ProgressPreference='SilentlyContinue'; Invoke-WebRequest -Uri 'https://archive.apache.org/dist/maven/maven-3/3.9.11/binaries/apache-maven-3.9.11-bin.zip' -OutFile \"$env:USERPROFILE\.m2\maven.zip\"; Expand-Archive -Force \"$env:USERPROFILE\.m2\maven.zip\" \"$env:USERPROFILE\.m2\""
)
set "PATH=%MVN_HOME%\bin;%PATH%"

echo.
echo  ================================================
echo   SpaCita arrancando... (la primera vez tarda unos minutos)
echo   Cuando diga "Started SpaCitaApplication" abre:
echo   http://localhost:8081
echo   Para apagar el servidor cierra esta ventana.
echo  ================================================
echo.
call mvn -q -B -DskipTests spring-boot:run
echo.
echo El servidor se detuvo.
pause
