-- =========================================================
-- AlmaStock - esquema de la base de datos (MySQL 8 / MariaDB 10.4+)
-- Sistema de inventario para bodegas, almacenes y supermercados.
--
-- Tablas:
--   usuarios                Personas que entran al sistema (admin u operador)
--   proveedores             Empresas que abastecen los productos
--   productos               Catálogo con stock actual y stock mínimo
--   movimientos_inventario  Kardex: cada entrada, salida o ajuste con su motivo
--
-- El stock de un producto solo cambia mediante movimientos.
-- Los datos de ejemplo los carga la aplicación con el perfil "demo"
-- (usuario demo / demo123), por eso este script no inserta filas.
-- =========================================================

CREATE DATABASE IF NOT EXISTS `almastock_db`
  DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE `almastock_db`;

CREATE TABLE IF NOT EXISTS `usuarios` (
  `id`        BIGINT       NOT NULL AUTO_INCREMENT,
  `nombre`    VARCHAR(100) NOT NULL,
  `email`     VARCHAR(150) DEFAULT NULL,
  `usuario`   VARCHAR(50)  NOT NULL,
  `clave`     VARCHAR(255) NOT NULL COMMENT 'Hash BCrypt',
  `rol`       VARCHAR(20)  NOT NULL COMMENT 'admin | operador',
  `estado`    TINYINT      DEFAULT 1,
  `creado_en` TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_usuarios_usuario` (`usuario`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS `proveedores` (
  `id`        BIGINT       NOT NULL AUTO_INCREMENT,
  `nombre`    VARCHAR(100) NOT NULL,
  `documento` VARCHAR(50)  NOT NULL COMMENT 'NIT',
  `telefono`  VARCHAR(50)  NOT NULL,
  `direccion` VARCHAR(150) NOT NULL,
  `email`     VARCHAR(100) DEFAULT NULL,
  `creado_en` DATETIME     DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS `productos` (
  `id`            BIGINT        NOT NULL AUTO_INCREMENT,
  `codigo`        VARCHAR(50)   NOT NULL,
  `nombre`        VARCHAR(150)  NOT NULL,
  `descripcion`   TEXT          DEFAULT NULL,
  `precio_compra` DECIMAL(10,2) NOT NULL,
  `precio_venta`  DECIMAL(10,2) NOT NULL,
  `stock`         INT           DEFAULT 0,
  `stock_minimo`  INT           DEFAULT 5,
  `activo`        TINYINT(1)    DEFAULT 1 COMMENT '0 = desactivado, conserva su historial',
  `imagen`        VARCHAR(255)  DEFAULT NULL,
  `proveedor_id`  BIGINT        DEFAULT NULL,
  `creado_en`     TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `created_at`    TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_productos_codigo` (`codigo`),
  KEY `idx_productos_proveedor` (`proveedor_id`),
  CONSTRAINT `fk_productos_proveedor` FOREIGN KEY (`proveedor_id`) REFERENCES `proveedores` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS `movimientos_inventario` (
  `id`               BIGINT       NOT NULL AUTO_INCREMENT,
  `producto_id`      BIGINT       NOT NULL,
  `tipo`             VARCHAR(20)  NOT NULL COMMENT 'ENTRADA | SALIDA | AJUSTE',
  `motivo_categoria` VARCHAR(30)  DEFAULT NULL COMMENT 'COMPRA, VENTA, DANO, VENCIMIENTO, CONTEO_FISICO...',
  `cantidad`         INT          NOT NULL,
  `stock_anterior`   INT          NOT NULL,
  `stock_resultante` INT          NOT NULL,
  `motivo`           VARCHAR(255) DEFAULT NULL COMMENT 'Detalle libre',
  `referencia`       VARCHAR(60)  DEFAULT NULL COMMENT 'Factura, remisión o acta',
  `usuario`          VARCHAR(50)  DEFAULT NULL,
  `fecha`            DATETIME     NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_movimientos_producto` (`producto_id`),
  KEY `idx_movimientos_fecha` (`fecha`),
  CONSTRAINT `fk_movimientos_producto` FOREIGN KEY (`producto_id`) REFERENCES `productos` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
