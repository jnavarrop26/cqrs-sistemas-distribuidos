-- Script de creación de tabla para el Check-in Service
-- Base de datos: PostgreSQL en Neon

CREATE TABLE IF NOT EXISTS checkins (
    boleta_id    VARCHAR(36)  PRIMARY KEY,
    nombre       VARCHAR(100) NOT NULL,
    cedula       VARCHAR(12)  NOT NULL,
    correo       VARCHAR(100) NOT NULL,
    telefono     VARCHAR(10)  NOT NULL,
    ciudad       VARCHAR(50)  NOT NULL,
    puerta       SMALLINT     NOT NULL,
    tipo         VARCHAR(20)  NOT NULL,
    ingresado_en TIMESTAMP    DEFAULT NOW()
);

-- Índices para mejorar rendimiento en consultas comunes
CREATE INDEX IF NOT EXISTS idx_checkins_cedula ON checkins(cedula);
CREATE INDEX IF NOT EXISTS idx_checkins_puerta ON checkins(puerta);
CREATE INDEX IF NOT EXISTS idx_checkins_tipo ON checkins(tipo);
CREATE INDEX IF NOT EXISTS idx_checkins_ingresado_en ON checkins(ingresado_en);
