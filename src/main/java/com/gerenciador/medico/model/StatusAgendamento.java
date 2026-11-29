package com.gerenciador.medico.model;

import java.util.List;

public enum StatusAgendamento {
    AGENDADO,
    CONFIRMADO,
    CANCELADO,
    REALIZADO,
    FALTOU;

    public static final List<StatusAgendamento> ATIVOS = List.of(AGENDADO, CONFIRMADO);

    public boolean isAtivo() {
        return ATIVOS.contains(this);
    }
}