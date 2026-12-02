package com.gerenciador.medico.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.gerenciador.medico.model.Consulta;

public interface ConsultaRepository extends JpaRepository<Consulta, Long> {

    boolean existsByAgendamentoId(Long agendamentoId);

    @EntityGraph(attributePaths = {
            "agendamento", "agendamento.paciente", "agendamento.medico", "agendamento.medico.especialidade" })
    @Query("""
            select c from Consulta c
            where (:pacienteId is null or c.agendamento.paciente.id = :pacienteId)
              and (:medicoId is null or c.agendamento.medico.id = :medicoId)
            """)
    Page<Consulta> buscar(@Param("pacienteId") Long pacienteId,
            @Param("medicoId") Long medicoId,
            Pageable pageable);

    @EntityGraph(attributePaths = { "agendamento", "agendamento.medico", "agendamento.medico.especialidade" })
    @Query("""
            select c from Consulta c
            where c.agendamento.paciente.id = :pacienteId
            order by c.agendamento.dataHora desc
            """)
    List<Consulta> buscarHistoricoDoPaciente(@Param("pacienteId") Long pacienteId);
}