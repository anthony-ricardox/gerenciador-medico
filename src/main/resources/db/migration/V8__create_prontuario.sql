CREATE TABLE prontuario (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    paciente_id BIGINT NOT NULL,
    tipo_sanguineo VARCHAR(20),
    alergias VARCHAR(2000),
    doencas_cronicas VARCHAR(2000),
    medicamentos_em_uso VARCHAR(2000),
    observacoes VARCHAR(2000),
    criado_em DATETIME NOT NULL,
    atualizado_em DATETIME NOT NULL,
    CONSTRAINT uk_prontuario_paciente UNIQUE (paciente_id),
    CONSTRAINT fk_prontuario_paciente FOREIGN KEY (paciente_id) REFERENCES paciente (id)
);

-- abre um prontuário vazio para cada paciente que já existe no banco
INSERT INTO prontuario (paciente_id, criado_em, atualizado_em)
SELECT id, NOW(), NOW() FROM paciente;
