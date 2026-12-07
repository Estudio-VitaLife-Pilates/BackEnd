package com.pilates.thais.almeida.mapper;

import com.pilates.thais.almeida.dto.plano.PlanoDetailsResponseDto;
import com.pilates.thais.almeida.entity.Aluno;
import com.pilates.thais.almeida.entity.AlunoPlano;
import com.pilates.thais.almeida.entity.Plano;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlanoMapperTest {

    @Test
    void deveFiltrarPlanosExpiradosEDeduplicarPorAluno() {
        Plano plano = new Plano();
        plano.setId(1);
        plano.setNome("Mensal 2x");
        plano.setFrequenciaSemanal(2);
        plano.setValidadeDias(30);
        plano.setValorMensal(280.0);

        Aluno aluno1 = new Aluno();
        aluno1.setId(10);
        aluno1.setNome("Ana");
        aluno1.setAtivo(true);

        Aluno aluno2 = new Aluno();
        aluno2.setId(20);
        aluno2.setNome("Bruno");
        aluno2.setAtivo(true);

        Aluno alunoInativo = new Aluno();
        alunoInativo.setId(30);
        alunoInativo.setNome("Carlos");
        alunoInativo.setAtivo(false);

        LocalDate hoje = LocalDate.now();

        AlunoPlano expiradoComAtivoTrue = new AlunoPlano();
        expiradoComAtivoTrue.setId(1);
        expiradoComAtivoTrue.setAluno(aluno1);
        expiradoComAtivoTrue.setPlano(plano);
        expiradoComAtivoTrue.setAtivo(true);
        expiradoComAtivoTrue.setDataInicio(hoje.minusMonths(3));
        expiradoComAtivoTrue.setDataFim(hoje.minusDays(1));

        AlunoPlano vigente1 = new AlunoPlano();
        vigente1.setId(2);
        vigente1.setAluno(aluno1);
        vigente1.setPlano(plano);
        vigente1.setAtivo(true);
        vigente1.setDataInicio(hoje.minusDays(5));
        vigente1.setDataFim(hoje.plusDays(25));

        AlunoPlano vigente2Duplicado = new AlunoPlano();
        vigente2Duplicado.setId(3);
        vigente2Duplicado.setAluno(aluno1);
        vigente2Duplicado.setPlano(plano);
        vigente2Duplicado.setAtivo(true);
        vigente2Duplicado.setDataInicio(hoje);
        vigente2Duplicado.setDataFim(hoje.plusDays(30));

        AlunoPlano inativo = new AlunoPlano();
        inativo.setId(4);
        inativo.setAluno(aluno2);
        inativo.setPlano(plano);
        inativo.setAtivo(false);
        inativo.setDataInicio(hoje.minusDays(10));
        inativo.setDataFim(hoje.plusDays(20));

        AlunoPlano planoDeAlunoInativo = new AlunoPlano();
        planoDeAlunoInativo.setId(5);
        planoDeAlunoInativo.setAluno(alunoInativo);
        planoDeAlunoInativo.setPlano(plano);
        planoDeAlunoInativo.setAtivo(true);
        planoDeAlunoInativo.setDataInicio(hoje.minusDays(5));
        planoDeAlunoInativo.setDataFim(hoje.plusDays(25));

        plano.setAlunoPlanos(List.of(expiradoComAtivoTrue, vigente1, vigente2Duplicado, inativo, planoDeAlunoInativo));

        PlanoDetailsResponseDto dto = PlanoMapper.toResponseDetails(plano);

        assertEquals(1, dto.getAlunos().size());
        assertEquals(10, dto.getAlunos().get(0).getIdAluno());
        assertEquals(3, dto.getAlunos().get(0).getIdPlanoAluno());
    }
}
