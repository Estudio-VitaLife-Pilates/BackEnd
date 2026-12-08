package com.pilates.thais.almeida.repository;

import com.pilates.thais.almeida.entity.Aluno;
import com.pilates.thais.almeida.entity.AlunoPlano;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface AlunoRepository extends JpaRepository<Aluno, Integer>, JpaSpecificationExecutor<Aluno> {
    List<Aluno> findAllByNomeContainingIgnoreCase(String nome);

    boolean existsAlunoByEmail(String email);

    long countByAtivoTrue();

    long countByAtivoFalse();

    long countByDataCadastroBetween(LocalDate inicio, LocalDate fim);

    List<Aluno> findAllByOrderByDataCadastroDesc(Pageable pageable);
}
