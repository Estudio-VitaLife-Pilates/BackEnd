package com.pilates.thais.almeida.controller;

import com.pilates.thais.almeida.dto.aula.AulaRequestDto;
import com.pilates.thais.almeida.entity.Aluno;
import com.pilates.thais.almeida.entity.Aula;
import com.pilates.thais.almeida.entity.AulaAluno;
import com.pilates.thais.almeida.service.AulaService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;
import java.util.List;

@ExtendWith(MockitoExtension.class)
class AulaControllerTest {

    @Mock
    private AulaService aulaService;

    private AulaController controller;

    @BeforeEach
    void setUp() {
        controller = new AulaController(aulaService);
    }

    private Aula criarAula(Integer id) {
        Aula aula = new Aula();
        aula.setId(id);
        aula.setDataAula(LocalDate.now());
        aula.setMarcada(true);
        return aula;
    }

    private AulaAluno criarAulaAluno(Integer id, Aula aula) {
        Aluno aluno = new Aluno();
        aluno.setId(1);
        aluno.setNome("Maria");
        aluno.setTelefone("11999990000");

        AulaAluno aulaAluno = new AulaAluno();
        aulaAluno.setId(id);
        aulaAluno.setAula(aula);
        aulaAluno.setAluno(aluno);
        aulaAluno.setStatus("AGENDADO");
        return aulaAluno;
    }

    @Test
    @DisplayName("obterTodas deve retornar 200 com a lista de aulas")
    void obterTodasRetorna200() {
        Mockito.when(aulaService.obterTodas()).thenReturn(List.of(criarAula(1)));

        ResponseEntity<?> resposta = controller.obterTodas();

        Assertions.assertEquals(200, resposta.getStatusCode().value());
        Assertions.assertEquals(1, ((List<?>) resposta.getBody()).size());
    }

    @Test
    @DisplayName("obterTodasComDetalhes deve retornar 200 com os detalhes das aulas")
    void obterTodasComDetalhesRetorna200() {
        Mockito.when(aulaService.obterTodas()).thenReturn(List.of(criarAula(1)));

        ResponseEntity<?> resposta = controller.obterTodasComDetalhes();

        Assertions.assertEquals(200, resposta.getStatusCode().value());
    }

    @Test
    @DisplayName("obterPorId deve retornar 200 com a aula encontrada")
    void obterPorIdRetorna200() {
        Mockito.when(aulaService.obterPorId(1)).thenReturn(criarAula(1));

        ResponseEntity<?> resposta = controller.obterPorId(1);

        Assertions.assertEquals(200, resposta.getStatusCode().value());
    }

    @Test
    @DisplayName("obterPorIdComDetalhes deve retornar 200 com os detalhes da aula")
    void obterPorIdComDetalhesRetorna200() {
        Mockito.when(aulaService.obterPorId(1)).thenReturn(criarAula(1));

        ResponseEntity<?> resposta = controller.obterPorIdComDetalhes(1);

        Assertions.assertEquals(200, resposta.getStatusCode().value());
    }

    @Test
    @DisplayName("buscarPorData deve retornar 200 com as aulas da data informada")
    void buscarPorDataRetorna200() {
        LocalDate data = LocalDate.now();
        Mockito.when(aulaService.buscarPorData(data)).thenReturn(List.of(criarAula(1)));

        ResponseEntity<?> resposta = controller.buscarPorData(data);

        Assertions.assertEquals(200, resposta.getStatusCode().value());
    }

    @Test
    @DisplayName("criar deve retornar 201 com a aula criada")
    void criarRetorna201() {
        AulaRequestDto request = new AulaRequestDto(1, 2, LocalDate.now(), true);
        Mockito.when(aulaService.criarAula(Mockito.eq(1), Mockito.eq(2), Mockito.any())).thenReturn(criarAula(5));

        ResponseEntity<?> resposta = controller.criar(request);

        Assertions.assertEquals(201, resposta.getStatusCode().value());
    }

    @Test
    @DisplayName("editar deve retornar 200 com a aula editada")
    void editarRetorna200() {
        AulaRequestDto request = new AulaRequestDto(1, 2, LocalDate.now(), true);
        Mockito.when(aulaService.editarAula(Mockito.eq(5), Mockito.any())).thenReturn(criarAula(5));

        ResponseEntity<?> resposta = controller.editar(request, 5);

        Assertions.assertEquals(200, resposta.getStatusCode().value());
    }

    @Test
    @DisplayName("deletarAula deve retornar 204 e chamar o servico")
    void deletarAulaRetorna204() {
        ResponseEntity<Void> resposta = controller.deletarAula(1);

        Assertions.assertEquals(204, resposta.getStatusCode().value());
        Mockito.verify(aulaService).deletarAula(1);
    }

    @Test
    @DisplayName("desativarAula deve retornar 204 e chamar o servico")
    void desativarAulaRetorna204() {
        ResponseEntity<Void> resposta = controller.desativarAula(1);

        Assertions.assertEquals(204, resposta.getStatusCode().value());
        Mockito.verify(aulaService).desativarAula(1);
    }

    @Test
    @DisplayName("reativarAula deve retornar 204 e chamar o servico")
    void reativarAulaRetorna204() {
        ResponseEntity<Void> resposta = controller.reativarAula(1);

        Assertions.assertEquals(204, resposta.getStatusCode().value());
        Mockito.verify(aulaService).reativarAula(1);
    }

    @Test
    @DisplayName("trocarProfessor deve retornar 200 com a aula atualizada")
    void trocarProfessorRetorna200() {
        Mockito.when(aulaService.trocarProfessor(1, 2)).thenReturn(criarAula(1));

        ResponseEntity<?> resposta = controller.trocarProfessor(1, 2);

        Assertions.assertEquals(200, resposta.getStatusCode().value());
    }

    @Test
    @DisplayName("buscarAlunosProximaAulaDaTurma deve retornar lista vazia quando nao ha proxima aula")
    void buscarAlunosProximaAulaDaTurmaSemProximaAulaRetornaListaVazia() {
        Mockito.when(aulaService.buscarProximaAulaDaTurma(1)).thenReturn(null);

        ResponseEntity<?> resposta = controller.buscarAlunosProximaAulaDaTurma(1);

        Assertions.assertTrue(((List<?>) resposta.getBody()).isEmpty());
        Mockito.verify(aulaService, Mockito.never()).listarAlunosDaAula(Mockito.any());
    }

    @Test
    @DisplayName("buscarAlunosProximaAulaDaTurma deve retornar os alunos da proxima aula quando ela existe")
    void buscarAlunosProximaAulaDaTurmaComProximaAulaRetornaAlunos() {
        Aula proximaAula = criarAula(10);
        AulaAluno aulaAluno = criarAulaAluno(1, proximaAula);

        Mockito.when(aulaService.buscarProximaAulaDaTurma(1)).thenReturn(proximaAula);
        Mockito.when(aulaService.listarAlunosDaAula(10)).thenReturn(List.of(aulaAluno));

        ResponseEntity<?> resposta = controller.buscarAlunosProximaAulaDaTurma(1);

        Assertions.assertEquals(1, ((List<?>) resposta.getBody()).size());
    }

    @Test
    @DisplayName("removerAlunoDaAula deve retornar 204 e chamar o servico")
    void removerAlunoDaAulaRetorna204() {
        ResponseEntity<Void> resposta = controller.removerAlunoDaAula(1);

        Assertions.assertEquals(204, resposta.getStatusCode().value());
        Mockito.verify(aulaService).removerAlunoDaAula(1);
    }

    @Test
    @DisplayName("listarAulasDoAluno deve retornar a pagina mapeada")
    void listarAulasDoAlunoRetornaPaginaMapeada() {
        Aula aula = criarAula(1);
        AulaAluno aulaAluno = criarAulaAluno(1, aula);
        Pageable pageable = PageRequest.of(0, 10);
        Page<AulaAluno> pagina = new PageImpl<>(List.of(aulaAluno), pageable, 1);

        Mockito.when(aulaService.listarAulasDoAlunoPaginado(1, pageable)).thenReturn(pagina);

        ResponseEntity<?> resposta = controller.listarAulasDoAluno(1, pageable);

        Assertions.assertEquals(1, ((Page<?>) resposta.getBody()).getTotalElements());
    }

    @Test
    @DisplayName("listarAlunosDaAula deve retornar os alunos da aula")
    void listarAlunosDaAulaRetornaAlunos() {
        Aula aula = criarAula(1);
        AulaAluno aulaAluno = criarAulaAluno(1, aula);
        Mockito.when(aulaService.listarAlunosDaAula(1)).thenReturn(List.of(aulaAluno));

        ResponseEntity<?> resposta = controller.listarAlunosDaAula(1);

        Assertions.assertEquals(1, ((List<?>) resposta.getBody()).size());
    }

    @Test
    @DisplayName("vagasDisponiveisNaAula deve retornar o numero de vagas")
    void vagasDisponiveisNaAulaRetornaNumeroDeVagas() {
        Mockito.when(aulaService.vagasDisponiveisNaAula(1)).thenReturn(5);

        ResponseEntity<Integer> resposta = controller.vagasDisponiveisNaAula(1);

        Assertions.assertEquals(5, resposta.getBody());
    }

    @Test
    @DisplayName("buscarProximasAulasDaTurma deve retornar as proximas aulas")
    void buscarProximasAulasDaTurmaRetornaAulas() {
        Mockito.when(aulaService.listarProximasAulasDaTurma(1)).thenReturn(List.of(criarAula(1)));

        ResponseEntity<?> resposta = controller.buscarProximasAulasDaTurma(1);

        Assertions.assertEquals(200, resposta.getStatusCode().value());
    }

    @Test
    @DisplayName("buscarAulasAnterioresDaTurma deve retornar as aulas anteriores")
    void buscarAulasAnterioresDaTurmaRetornaAulas() {
        Mockito.when(aulaService.listarAulasAnterioresDaTurma(1)).thenReturn(List.of(criarAula(1)));

        ResponseEntity<?> resposta = controller.buscarAulasAnterioresDaTurma(1);

        Assertions.assertEquals(200, resposta.getStatusCode().value());
    }

    @Test
    @DisplayName("cancelarAulaDoAluno deve retornar 204 e chamar o servico")
    void cancelarAulaDoAlunoRetorna204() {
        ResponseEntity<Void> resposta = controller.cancelarAulaDoAluno(1);

        Assertions.assertEquals(204, resposta.getStatusCode().value());
        Mockito.verify(aulaService).cancelarAulaDoAluno(1);
    }

    @Test
    @DisplayName("marcarFaltaDoAluno deve retornar 204 e chamar o servico")
    void marcarFaltaDoAlunoRetorna204() {
        ResponseEntity<Void> resposta = controller.marcarFaltaDoAluno(1);

        Assertions.assertEquals(204, resposta.getStatusCode().value());
        Mockito.verify(aulaService).marcarFaltaDoAluno(1);
    }

    @Test
    @DisplayName("listarAlunosAguardandoReagendamento deve retornar os ids dos alunos")
    void listarAlunosAguardandoReagendamentoRetornaIds() {
        Mockito.when(aulaService.listarAlunosAguardandoReagendamento()).thenReturn(List.of(1, 2));

        ResponseEntity<List<Integer>> resposta = controller.listarAlunosAguardandoReagendamento();

        Assertions.assertEquals(List.of(1, 2), resposta.getBody());
    }

    @Test
    @DisplayName("registrarReposicao deve retornar 201 com a reposicao registrada")
    void registrarReposicaoRetorna201() {
        Aula aula = criarAula(1);
        AulaAluno aulaAluno = criarAulaAluno(1, aula);

        AulaRequestDto.ReposicaoRequestDto request = new AulaRequestDto.ReposicaoRequestDto();
        request.setAlunoId(1);
        request.setAulaOrigemId(2);

        Mockito.when(aulaService.registrarReposicao(1, 2, 1)).thenReturn(aulaAluno);

        ResponseEntity<?> resposta = controller.registrarReposicao(1, request);

        Assertions.assertEquals(201, resposta.getStatusCode().value());
    }

    @Test
    @DisplayName("buscarProximaAulaInfo deve retornar a proxima aula da turma")
    void buscarProximaAulaInfoRetornaProximaAula() {
        Mockito.when(aulaService.buscarOuCriarProximaAulaDaTurma(1)).thenReturn(criarAula(9));

        ResponseEntity<?> resposta = controller.buscarProximaAulaInfo(1);

        Assertions.assertEquals(200, resposta.getStatusCode().value());
    }
}
