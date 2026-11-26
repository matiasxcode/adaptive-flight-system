@echo off
rem Wrapper de Maven para Windows: descarga Maven 3.9.x (una sola vez) y lo ejecuta.
setlocal
set "BASE=%~dp0"
set "URL="
for /f "usebackq tokens=1,* delims==" %%a in (`findstr /b "distributionUrl" "%BASE%.mvn\wrapper\maven-wrapper.properties"`) do set "URL=%%b"
if "%URL%"=="" (
  echo Falta distributionUrl en .mvn\wrapper\maven-wrapper.properties
  exit /b 1
)
for %%f in ("%URL%") do set "ZIP=%%~nxf"
set "NAME=%ZIP:-bin.zip=%"
set "DIR=%USERPROFILE%\.m2\wrapper\dists\%NAME%"
if not exist "%DIR%\%NAME%\bin\mvn.cmd" (
  echo Descargando %NAME% ...
  mkdir "%DIR%" 2>nul
  powershell -NoProfile -ExecutionPolicy Bypass -Command "[Net.ServicePointManager]::SecurityProtocol=[Net.SecurityProtocolType]::Tls12; Invoke-WebRequest -UseBasicParsing '%URL%' -OutFile '%DIR%\maven.zip'; Expand-Archive -Force '%DIR%\maven.zip' '%DIR%'; Remove-Item '%DIR%\maven.zip'"
  if errorlevel 1 exit /b 1
)
"%DIR%\%NAME%\bin\mvn.cmd" %*
exit /b %ERRORLEVEL%
