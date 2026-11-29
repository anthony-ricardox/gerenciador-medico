CREATE TABLE consulta (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    agendamento_id BIGINT NOT NULL,
    queixa_principal VARCHAR(2000) NOT NULL,
    diagnostico VARCHAR(2000) NOT NULL,
    prescricao VARCHAR(2000),
    observacoes VARCHAR(2000),
    registrada_em DATETIME NOT NULL,
    CONSTRAINT uk_consulta_agendamento UNIQUE (agendamento_id),
    CONSTRAINT fk_consulta_agendamento FOREIGN KEY (agendamento_id) REFERENCES agendamento (id)
);