@echo off
echo ========================================================
echo Starting ProjectRetent Spring Boot Backend (Port 8080)
echo ========================================================
set JAVA_HOME=C:\Program Files\Java\jdk-25.0.4
set MAVEN_USER_HOME=%~dp0.m2
cd /d "%~dp0server"

if exist "target\server-0.0.1-SNAPSHOT.jar" (
    echo Launching pre-built JAR package...
    "%JAVA_HOME%\bin\java.exe" -jar "target\server-0.0.1-SNAPSHOT.jar"
) else (
    echo Building and running via Maven Wrapper...
    call .\mvnw.cmd spring-boot:run
)
pause
