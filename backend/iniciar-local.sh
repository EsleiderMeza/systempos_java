#!/bin/sh
# Inicia AlmaStock (web + API) en http://localhost:8081 sin Docker ni MySQL.
cd "$(dirname "$0")" && ./mvnw spring-boot:run -Dspring-boot.run.profiles=local,demo
