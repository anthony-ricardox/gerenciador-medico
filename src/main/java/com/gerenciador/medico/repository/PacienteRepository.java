package com.gerenciador.medico.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.gerenciador.medico.model.Paciente;

public interface PacienteRepository extends JpaRepository<Paciente, Long> {

    @Override
    @EntityGraph(attributePaths = "convenio")
    Page<Paciente> findAll(Pageable pageable);

    @EntityGraph(attributePaths = "convenio")
    Page<Paciente> findByNomeContainingIgnoreCase(String nome, Pageable pageable);

    boolean existsByCpf(String cpf);

    boolean existsByCpfAndIdNot(String cpf, Long id);
}