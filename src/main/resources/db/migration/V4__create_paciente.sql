CREATE TABLE paciente (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nome VARCHAR(150) NOT NULL,
    cpf VARCHAR(11) NOT NULL UNIQUE,
    data_nascimento DATE NOT NULL,
    email VARCHAR(150),
    telefone VARCHAR(20),
    convenio_id BIGINT,
    numero_carteirinha VARCHAR(30),
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_paciente_convenio FOREIGN KEY (convenio_id) REFERENCES convenio (id)
);