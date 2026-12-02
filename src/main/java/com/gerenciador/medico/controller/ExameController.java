package com.gerenciador.medico.controller;

import java.net.URI;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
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

import com.gerenciador.medico.dto.CancelamentoRequest;
import com.gerenciador.medico.dto.ExameRequest;
import com.gerenciador.medico.dto.ExameResponse;
import com.gerenciador.medico.dto.ResultadoExameRequest;
import com.gerenciador.medico.model.StatusExame;
import com.gerenciador.medico.service.ExameService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/exames")
public class ExameController {

    private final ExameService service;

    public ExameController(ExameService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<ExameResponse> solicitar(@RequestBody @Valid ExameRequest request) {
        ExameResponse criado = service.solicitar(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(criado.id())
                .toUri();
        return ResponseEntity.created(location).body(criado);
    }

    @GetMapping
    public Page<ExameResponse> listar(
            @RequestParam(required = false) Long pacienteId,
            @RequestParam(required = false) Long consultaId,
            @RequestParam(required = false) StatusExame status,
            @ParameterObject @PageableDefault(size = 10, sort = "solicitadoEm", direction = Sort.Direction.DESC) Pageable pageable) {
        return service.listar(pacienteId, consultaId, status, pageable);
    }

    @GetMapping("/{id}")
    public ExameResponse buscarPorId(@PathVariable Long id) {
        return service.buscarPorId(id);
    }

    @PatchMapping("/{id}/resultado")
    public ResponseEntity<Void> registrarResultado(@PathVariable Long id,
            @RequestBody @Valid ResultadoExameRequest request) {
        service.registrarResultado(id, request);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/cancelar")
    public ResponseEntity<Void> cancelar(@PathVariable Long id,
            @RequestBody @Valid CancelamentoRequest request) {
        service.cancelar(id, request.motivo());
        return ResponseEntity.noContent().build();
    }
}