-- Esquema de la base de datos (compatible con H2 y la mayoría de motores SQL).
CREATE TABLE IF NOT EXISTS vuelo (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    escenario        VARCHAR(60)  NOT NULL,
    controlador_final VARCHAR(60) NOT NULL,
    error_medio_m  DOUBLE       NOT NULL,
    combustible_usado DOUBLE      NOT NULL,
    cambios          INT          NOT NULL,
    creado_en        TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS decision (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    vuelo_id    BIGINT       NOT NULL,
    tiempo      DOUBLE       NOT NULL,
    controlador VARCHAR(60)  NOT NULL,
    motivo      VARCHAR(255) NOT NULL,
    error_pct   DOUBLE       NOT NULL,
    turbulencia DOUBLE       NOT NULL,
    FOREIGN KEY (vuelo_id) REFERENCES vuelo(id) ON DELETE CASCADE
);
