package com.gerenciador.medico.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.gerenciador.medico.model.Medico;

import jakarta.persistence.LockModeType;

public interface MedicoRepository extends JpaRepository<Medico, Long> {

    // filtros opcionais: o que vier null é ignorado
    @EntityGraph(attributePaths = "especialidade")
    @Query("""
            select m from Medico m
            where (:especialidadeId is null or m.especialidade.id = :especialidadeId)
              and (:ativo is null or m.ativo = :ativo)
            """)
    Page<Medico> buscar(@Param("especialidadeId") Long especialidadeId,
            @Param("ativo") Boolean ativo,
            Pageable pageable);

    // SELECT ... FOR UPDATE: trava a linha do médico até o fim da transação.
    // Quem pedir a mesma trava espera a transação atual terminar.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Medico m where m.id = :id")
    Optional<Medico> buscarComTrava(@Param("id") Long id);

    boolean existsByCrmAndCrmUf(String crm, String crmUf);

    boolean existsByCrmAndCrmUfAndIdNot(String crm, String crmUf, Long id);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    boolean existsByEspecialidadeId(Long especialidadeId);
}
