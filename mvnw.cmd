@echo off
setlocal

set "MAVEN_VERSION=3.9.9"
set "WRAPPER_BASE=%USERPROFILE%\.m2\wrapper\dists\apache-maven-%MAVEN_VERSION%"
set "MAVEN_HOME=%WRAPPER_BASE%\apache-maven-%MAVEN_VERSION%"
set "DIST_URL=https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/%MAVEN_VERSION%/apache-maven-%MAVEN_VERSION%-bin.zip"

if not exist "%MAVEN_HOME%\bin\mvn.cmd" (
    echo Downloading Apache Maven %MAVEN_VERSION% to "%WRAPPER_BASE%" ...
    powershell -NoProfile -ExecutionPolicy Bypass -Command ^
        "$ErrorActionPreference = 'Stop'; " ^
        "[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12; " ^
        "New-Item -ItemType Directory -Force -Path '%WRAPPER_BASE%' | Out-Null; " ^
        "$zip = Join-Path '%WRAPPER_BASE%' 'apache-maven.zip'; " ^
        "Invoke-WebRequest -Uri '%DIST_URL%' -OutFile $zip -UseBasicParsing; " ^
        "Expand-Archive -Path $zip -DestinationPath '%WRAPPER_BASE%' -Force; " ^
        "Remove-Item $zip -Force"
    if errorlevel 1 (
        echo Failed to download or extract Apache Maven %MAVEN_VERSION%.
        exit /b 1
    )
)

call "%MAVEN_HOME%\bin\mvn.cmd" %*
exit /b %ERRORLEVEL%
