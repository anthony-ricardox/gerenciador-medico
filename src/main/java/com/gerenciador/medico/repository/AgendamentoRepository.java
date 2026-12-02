package com.gerenciador.medico.repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.gerenciador.medico.model.Agendamento;
import com.gerenciador.medico.model.StatusAgendamento;

import jakarta.persistence.LockModeType;

public interface AgendamentoRepository extends JpaRepository<Agendamento, Long> {

    // SELECT ... FOR UPDATE (veja o comentário em MedicoRepository)
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Agendamento a where a.id = :id")
    Optional<Agendamento> buscarComTrava(@Param("id") Long id);

    boolean existsByMedicoIdAndDataHoraAndStatusIn(
            Long medicoId, LocalDateTime dataHora, Collection<StatusAgendamento> status);

    boolean existsByPacienteIdAndDataHoraAndStatusIn(
            Long pacienteId, LocalDateTime dataHora, Collection<StatusAgendamento> status);

    long countByMedicoIdAndStatusInAndDataHoraAfter(
            Long medicoId, Collection<StatusAgendamento> status, LocalDateTime dataHora);

    long countByPacienteIdAndStatusInAndDataHoraAfter(
            Long pacienteId, Collection<StatusAgendamento> status, LocalDateTime dataHora);

    @EntityGraph(attributePaths = { "paciente", "medico", "medico.especialidade" })
    @Query("""
            select a from Agendamento a
            where (:medicoId is null or a.medico.id = :medicoId)
              and (:pacienteId is null or a.paciente.id = :pacienteId)
              and (:status is null or a.status = :status)
              and (:inicio is null or a.dataHora >= :inicio)
              and (:fim is null or a.dataHora < :fim)
            """)
    Page<Agendamento> buscar(@Param("medicoId") Long medicoId,
            @Param("pacienteId") Long pacienteId,
            @Param("status") StatusAgendamento status,
            @Param("inicio") LocalDateTime inicio,
            @Param("fim") LocalDateTime fim,
            Pageable pageable);
}