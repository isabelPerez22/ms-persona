CREATE TABLE IF NOT EXISTS personas (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  nombre VARCHAR(100) NOT NULL,
  correo VARCHAR(254) NOT NULL,
  CONSTRAINT uk_personas_correo UNIQUE (correo)
);

-- bootcamp_id no tiene FK porque los bootcamps viven en la base de ms-bootcamp
CREATE TABLE IF NOT EXISTS persona_bootcamp (
  persona_id BIGINT NOT NULL,
  bootcamp_id BIGINT NOT NULL,
  fecha_inscripcion DATETIME NOT NULL,
  PRIMARY KEY (persona_id, bootcamp_id),
  INDEX idx_persona_bootcamp_bootcamp_id (bootcamp_id),
  CONSTRAINT fk_persona_bootcamp_persona FOREIGN KEY (persona_id) REFERENCES personas(id)
);
