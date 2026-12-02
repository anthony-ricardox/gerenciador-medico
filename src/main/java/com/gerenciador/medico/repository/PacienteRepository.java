package com.gerenciador.medico.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.gerenciador.medico.model.Paciente;

import jakarta.persistence.LockModeType;

public interface PacienteRepository extends JpaRepository<Paciente, Long> {

    // filtros opcionais: o que vier null é ignorado
    @EntityGraph(attributePaths = "convenio")
    @Query("""
            select p from Paciente p
            where (:nome is null or lower(p.nome) like lower(concat('%', :nome, '%')))
              and (:ativo is null or p.ativo = :ativo)
            """)
    Page<Paciente> buscar(@Param("nome") String nome,
            @Param("ativo") Boolean ativo,
            Pageable pageable);

    // SELECT ... FOR UPDATE (veja o comentário em MedicoRepository)
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Paciente p where p.id = :id")
    Optional<Paciente> buscarComTrava(@Param("id") Long id);

    boolean existsByCpf(String cpf);

    boolean existsByCpfAndIdNot(String cpf, Long id);
}
