
package com.gerenciador.medico.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.gerenciador.medico.model.Prontuario;

public interface ProntuarioRepository extends JpaRepository<Prontuario, Long> {

    @EntityGraph(attributePaths = "paciente")
    Optional<Prontuario> findByPacienteId(Long pacienteId);

    boolean existsByPacienteId(Long pacienteId);
}
