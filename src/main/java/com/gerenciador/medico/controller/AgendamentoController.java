package com.gerenciador.medico.controller;

import java.net.URI;
import java.time.LocalDate;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.gerenciador.medico.dto.AgendamentoRequest;
import com.gerenciador.medico.dto.AgendamentoResponse;
import com.gerenciador.medico.dto.CancelamentoRequest;
import com.gerenciador.medico.dto.ReagendamentoRequest;
import com.gerenciador.medico.model.StatusAgendamento;
import com.gerenciador.medico.service.AgendamentoService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/agendamentos")
public class AgendamentoController {

    private final AgendamentoService service;

    public AgendamentoController(AgendamentoService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<AgendamentoResponse> criar(@RequestBody @Valid AgendamentoRequest request) {
        AgendamentoResponse criado = service.criar(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(criado.id())
                .toUri();
        return ResponseEntity.created(location).body(criado);
    }

    @GetMapping
    public Page<AgendamentoResponse> listar(
            @RequestParam(required = false) Long medicoId,
            @RequestParam(required = false) Long pacienteId,
            @RequestParam(required = false) StatusAgendamento status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
            @ParameterObject @PageableDefault(size = 10, sort = "dataHora") Pageable pageable) {
        return service.listar(medicoId, pacienteId, status, data, pageable);
    }

    @GetMapping("/{id}")
    public AgendamentoResponse buscarPorId(@PathVariable Long id) {
        return service.buscarPorId(id);
    }

    @PatchMapping("/{id}/confirmar")
    public ResponseEntity<Void> confirmar(@PathVariable Long id) {
        service.confirmar(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/cancelar")
    public ResponseEntity<Void> cancelar(@PathVariable Long id,
            @RequestBody @Valid CancelamentoRequest request) {
        service.cancelar(id, request.motivo());
        return ResponseEntity.noContent().build();
    }

    // devolve o agendamento com o novo horário (status volta para AGENDADO)
    @PatchMapping("/{id}/reagendar")
    public AgendamentoResponse reagendar(@PathVariable Long id,
            @RequestBody @Valid ReagendamentoRequest request) {
        return service.reagendar(id, request.dataHora());
    }

    @PatchMapping("/{id}/falta")
    public ResponseEntity<Void> registrarFalta(@PathVariable Long id) {
        service.registrarFalta(id);
        return ResponseEntity.noContent().build();
    }
}