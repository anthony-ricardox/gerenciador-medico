CREATE TABLE agendamento (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    paciente_id BIGINT NOT NULL,
    medico_id BIGINT NOT NULL,
    data_hora DATETIME NOT NULL,
    status VARCHAR(20) NOT NULL,
    observacao VARCHAR(255),
    motivo_cancelamento VARCHAR(255),
    criado_em DATETIME NOT NULL,
    CONSTRAINT fk_agendamento_paciente FOREIGN KEY (paciente_id) REFERENCES paciente (id),
    CONSTRAINT fk_agendamento_medico FOREIGN KEY (medico_id) REFERENCES medico (id)
);

CREATE INDEX idx_agendamento_medico_data ON agendamento (medico_id, data_hora);
CREATE INDEX idx_agendamento_paciente_data ON agendamento (paciente_id, data_hora);