@echo off
REM Inicia AlmaStock (web + API) en http://localhost:8081 sin Docker ni MySQL.
REM Usuario de demostracion: demo / demo123
cd /d "%~dp0"
call mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=local,demo
