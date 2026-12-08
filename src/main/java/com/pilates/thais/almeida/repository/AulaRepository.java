package com.pilates.thais.almeida.repository;

import com.pilates.thais.almeida.entity.Aula;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface AulaRepository extends JpaRepository<Aula, Integer> {
    List<Aula> findAllByDataAula(LocalDate dataAula);
    Optional<Aula> findByDataAulaAndTurma_Id(LocalDate dataAula, Integer turmaId);

    boolean existsAulaByDataAulaAndTurma_Id(LocalDate dataAula, Integer turmaId);

    boolean existsAulaById(Integer id);

    List<Aula> findAllByDataAulaAfterAndTurma_Id(LocalDate dataAulaAfter, Integer turmaId);

    List<Aula> findAllByDataAulaBeforeAndTurma_IdOrderByDataAulaDesc(LocalDate dataAulaBefore, Integer turmaId);

    Optional<Aula> findFirstByTurma_IdAndDataAulaGreaterThanEqualOrderByDataAulaAsc(Integer turmaId, LocalDate data);

    long countByDataAulaBetweenAndMarcadaTrue(LocalDate inicio, LocalDate fim);

    @Query("SELECT COUNT(DISTINCT a.turma.id) FROM Aula a WHERE a.dataAula BETWEEN :inicio AND :fim AND a.marcada = true")
    long countDistinctTurmaByDataAulaBetweenAndMarcadaTrue(@Param("inicio") LocalDate inicio, @Param("fim") LocalDate fim);

    long countByDataAulaBetweenAndMarcadaFalse(LocalDate inicio, LocalDate fim);

    List<Aula> findAllByDataAulaBetween(LocalDate inicio, LocalDate fim);

    List<Aula> findAllByDataAulaAndMarcadaTrue(LocalDate dataAula);

    List<Aula> findAllByDataAulaBetweenAndMarcadaTrue(LocalDate inicio, LocalDate fim);
}
