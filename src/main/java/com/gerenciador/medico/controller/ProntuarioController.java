package com.gerenciador.medico.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.gerenciador.medico.dto.ProntuarioRequest;
import com.gerenciador.medico.dto.ProntuarioResponse;
import com.gerenciador.medico.service.ProntuarioService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/pacientes/{pacienteId}/prontuario")
public class ProntuarioController {

    private final ProntuarioService service;

    public ProntuarioController(ProntuarioService service) {
        this.service = service;
    }

    @GetMapping
    public ProntuarioResponse buscar(@PathVariable Long pacienteId) {
        return service.buscarPorPaciente(pacienteId);
    }

    // PUT substitui o prontuário inteiro: campo que não vier fica vazio
    @PutMapping
    public ProntuarioResponse atualizar(@PathVariable Long pacienteId,
                                        @RequestBody @Valid ProntuarioRequest request) {
        return service.atualizar(pacienteId, request);
    }

    // PATCH altera só os campos enviados (o resto fica como estava)
    @PatchMapping
    public ProntuarioResponse atualizarParcialmente(@PathVariable Long pacienteId,
                                                    @RequestBody @Valid ProntuarioRequest request) {
        return service.atualizarParcialmente(pacienteId, request);
    }
}