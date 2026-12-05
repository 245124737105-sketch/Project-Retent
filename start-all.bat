@echo off
echo ========================================================
echo Launching ProjectRetent Full Stack Prototype
echo ========================================================
echo 1. Starting Spring Boot REST Backend on http://localhost:8080 ...
start "ProjectRetent Backend (Spring Boot)" cmd /k "run-server.bat"

echo 2. Starting Angular Client on http://localhost:4200 ...
start "ProjectRetent Frontend (Angular)" cmd /k "run-client.bat"

echo.
echo Both servers are launching in separate windows!
echo Once started:
echo   - Web App: http://localhost:4200
echo   - Backend APIs: http://localhost:8080/api/dashboard/stats
echo   - H2 Database Console: http://localhost:8080/h2-console
echo.
pause
