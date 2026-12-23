-- ============================================================
-- El Fogón de Piura - Base de datos
-- ============================================================
-- IMPORTANTE:
-- Este archivo reemplaza al script antiguo del Avance 2, que
-- incluía DROP DATABASE y borraba todos los datos existentes.
--
-- Las tablas, índices, datos iniciales y migraciones (V1 y V2)
-- ya NO se ejecutan desde aquí: Spring Boot las administra con
-- Flyway al arrancar la aplicación (ver src/main/resources/db/migration).
--
-- Si necesitas crear manualmente la base de datos vacía antes del
-- primer arranque, ejecuta únicamente esta sentencia:
-- ============================================================

CREATE DATABASE IF NOT EXISTS el_fogon_piura
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
