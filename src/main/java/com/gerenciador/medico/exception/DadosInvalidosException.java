package com.gerenciador.medico.exception;

// Erro nos dados enviados que só dá para descobrir no service, como comparar dois campos
// (ex.: fim da vigência antes do início). Vira 400 no mesmo formato da validação:
// {"errors": {"campo": "mensagem"}}
public class DadosInvalidosException extends RuntimeException {

    private final String campo;

    public DadosInvalidosException(String campo, String mensagem) {
        super(mensagem);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }
}
