package com.gerenciador.medico.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.gerenciador.medico.model.Exame;
import com.gerenciador.medico.model.StatusExame;

import jakarta.persistence.LockModeType;

public interface ExameRepository extends JpaRepository<Exame, Long> {

    boolean existsByConsultaIdAndNomeIgnoreCaseAndStatus(Long consultaId, String nome, StatusExame status);

    // SELECT ... FOR UPDATE (veja o comentário em MedicoRepository)
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Exame e where e.id = :id")
    Optional<Exame> buscarComTrava(@Param("id") Long id);

    @EntityGraph(attributePaths = {
            "consulta", "consulta.agendamento", "consulta.agendamento.paciente", "consulta.agendamento.medico" })
    @Query("""
            select e from Exame e
            where (:pacienteId is null or e.consulta.agendamento.paciente.id = :pacienteId)
              and (:consultaId is null or e.consulta.id = :consultaId)
              and (:status is null or e.status = :status)
            """)
    Page<Exame> buscar(@Param("pacienteId") Long pacienteId,
            @Param("consultaId") Long consultaId,
            @Param("status") StatusExame status,
            Pageable pageable);

    @Query("""
            select e from Exame e
            where e.consulta.agendamento.paciente.id = :pacienteId
            order by e.solicitadoEm
            """)
    List<Exame> buscarPorPaciente(@Param("pacienteId") Long pacienteId);
}