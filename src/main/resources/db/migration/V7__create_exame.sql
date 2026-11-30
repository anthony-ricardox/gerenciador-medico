CREATE TABLE exame (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    consulta_id BIGINT NOT NULL,
    nome VARCHAR(150) NOT NULL,
    observacao VARCHAR(500),
    status VARCHAR(20) NOT NULL,
    resultado VARCHAR(4000),
    data_realizacao DATE,
    motivo_cancelamento VARCHAR(255),
    solicitado_em DATETIME NOT NULL,
    CONSTRAINT fk_exame_consulta FOREIGN KEY (consulta_id) REFERENCES consulta (id)
);