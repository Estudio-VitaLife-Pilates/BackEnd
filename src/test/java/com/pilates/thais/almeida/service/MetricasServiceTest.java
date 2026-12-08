package com.pilates.thais.almeida.service;

import com.pilates.thais.almeida.dto.dashboard.AlunoRecenteResponseDto;
import com.pilates.thais.almeida.dto.dashboard.AulaHojeResponseDto;
import com.pilates.thais.almeida.dto.dashboard.DashboardAlertaResponseDto;
import com.pilates.thais.almeida.dto.dashboard.DashboardKpisResponseDto;
import com.pilates.thais.almeida.dto.dashboard.DesempenhoMensalResponseDto;
import com.pilates.thais.almeida.dto.dashboard.MetricasAlunoResponseDto;
import com.pilates.thais.almeida.dto.dashboard.MetricasAulaResponseDto;
import com.pilates.thais.almeida.entity.Aluno;
import com.pilates.thais.almeida.entity.AlunoPlano;
import com.pilates.thais.almeida.entity.Aula;
import com.pilates.thais.almeida.entity.Plano;
import com.pilates.thais.almeida.entity.Professor;
import com.pilates.thais.almeida.entity.Turma;
import com.pilates.thais.almeida.repository.AlunoPlanoRepository;
import com.pilates.thais.almeida.repository.AlunoRepository;
import com.pilates.thais.almeida.repository.AlunoTurmaRepository;
import com.pilates.thais.almeida.repository.AulaAlunoRepository;
import com.pilates.thais.almeida.repository.AulaRepository;
import com.pilates.thais.almeida.repository.TurmaRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.PageRequest;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.List;

@ExtendWith(MockitoExtension.class)
class MetricasServiceTest {

    @Mock
    private AlunoRepository alunoRepository;

    @Mock
    private AulaRepository aulaRepository;

    @Mock
    private AulaAlunoRepository aulaAlunoRepository;

    @Mock
    private AlunoPlanoRepository alunoPlanoRepository;

    @Mock
    private AlunoTurmaRepository alunoTurmaRepository;

    @Mock
    private TurmaRepository turmaRepository;

    @InjectMocks
    private MetricasService service;

    @Test
    @DisplayName("Deve basear 'aulas canceladas' e 'remarcadas' na mesma origem (faltas de alunos), nao em aulas inteiras desativadas")
    void obterAlertasUsaFaltasDeAlunosComoBaseParaCanceladasERemarcadas() {
        // Given
        Mockito.when(aulaAlunoRepository.countAguardandoReagendamento()).thenReturn(2L);
        Mockito.when(aulaAlunoRepository.countFaltasNoPeriodo(ArgumentMatchers.any(LocalDate.class), ArgumentMatchers.any(LocalDate.class)))
                .thenReturn(5L);
        Mockito.when(aulaAlunoRepository.countFaltasRemarcadasNoPeriodo(ArgumentMatchers.any(LocalDate.class), ArgumentMatchers.any(LocalDate.class)))
                .thenReturn(3L);
        Mockito.when(alunoRepository.countByDataCadastroBetween(ArgumentMatchers.any(LocalDate.class), ArgumentMatchers.any(LocalDate.class)))
                .thenReturn(1L);
        Mockito.when(alunoPlanoRepository.countByAtivoFalseAndDataFimBetween(ArgumentMatchers.any(LocalDate.class), ArgumentMatchers.any(LocalDate.class)))
                .thenReturn(0L);

        // When
        DashboardAlertaResponseDto resultado = service.obterAlertas();

        // Then
        Assertions.assertEquals(5L, resultado.getAulasCanceladasMes());
        Assertions.assertEquals(3L, resultado.getAulasRemarcadasMes());

        Mockito.verify(aulaAlunoRepository).countFaltasNoPeriodo(ArgumentMatchers.any(LocalDate.class), ArgumentMatchers.any(LocalDate.class));
        Mockito.verify(aulaAlunoRepository).countFaltasRemarcadasNoPeriodo(ArgumentMatchers.any(LocalDate.class), ArgumentMatchers.any(LocalDate.class));
        Mockito.verify(aulaRepository, Mockito.never()).countByDataAulaBetweenAndMarcadaFalse(ArgumentMatchers.any(), ArgumentMatchers.any());
    }

    @Test
    @DisplayName("Deve calcular taxa de remarcacao sobre as faltas (canceladas), nao sobre o total de aulas programadas")
    void obterMetricasAulasCalculaTaxaDeRemarcacaoSobreAsFaltas() {
        // Given
        YearMonth mes = YearMonth.of(2026, 10);
        Mockito.when(aulaAlunoRepository.countByStatusAndAula_DataAulaBetween(
                        ArgumentMatchers.eq("REALIZADA"), ArgumentMatchers.any(), ArgumentMatchers.any()))
                .thenReturn(20L); // agendamentos de aluno com presenca confirmada
        Mockito.when(aulaAlunoRepository.countByAula_DataAulaBetween(ArgumentMatchers.any(), ArgumentMatchers.any()))
                .thenReturn(25L); // total de agendamentos de aluno no mes, qualquer status
        Mockito.when(aulaAlunoRepository.countFaltasNoPeriodo(ArgumentMatchers.any(), ArgumentMatchers.any()))
                .thenReturn(10L); // faltas de alunos
        Mockito.when(aulaAlunoRepository.countFaltasRemarcadasNoPeriodo(ArgumentMatchers.any(), ArgumentMatchers.any()))
                .thenReturn(6L); // dessas faltas, quantas ja foram remarcadas

        // When
        MetricasAulaResponseDto resultado = service.obterMetricasAulas(mes);

        // Then
        Assertions.assertEquals(20L, resultado.getAulasRealizadas());
        Assertions.assertEquals(25L, resultado.getAulasProgramadas());
        Assertions.assertEquals(10L, resultado.getAulasCanceladas()); // faltas de alunos, nao sessoes
        Assertions.assertEquals(6L, resultado.getAulasRemarcadas());
        Assertions.assertEquals(0.6, resultado.getTaxaRemarcacao(), 0.0001); // 6/10, nao 6/25

        Mockito.verify(aulaRepository, Mockito.never())
                .countByDataAulaBetweenAndMarcadaTrue(ArgumentMatchers.any(), ArgumentMatchers.any());
    }

    @Test
    @DisplayName("Deve basear 'realizadas' do grafico de desempenho em AulaAluno (mesma granularidade de 'canceladas'), nao em sessoes de Aula")
    void obterDesempenhoMensalUsaAulaAlunoParaRealizadasNaMesmaGranularidadeDeCanceladas() {
        // Given
        Mockito.when(aulaAlunoRepository.countByStatusAndAula_DataAulaBetween(
                        ArgumentMatchers.eq("REALIZADA"), ArgumentMatchers.any(LocalDate.class), ArgumentMatchers.any(LocalDate.class)))
                .thenReturn(8L);
        Mockito.when(aulaAlunoRepository.countFaltasNoPeriodo(ArgumentMatchers.any(LocalDate.class), ArgumentMatchers.any(LocalDate.class)))
                .thenReturn(3L);

        // When
        java.util.List<DesempenhoMensalResponseDto> resultado = service.obterDesempenho("mensal");

        // Then
        Assertions.assertEquals(6, resultado.size());
        for (DesempenhoMensalResponseDto item : resultado) {
            Assertions.assertEquals(8L, item.getAulasRealizadas());
            Assertions.assertEquals(3L, item.getAulasCanceladas());
        }

        Mockito.verify(aulaRepository, Mockito.never())
                .countByDataAulaBetweenAndMarcadaTrue(ArgumentMatchers.any(), ArgumentMatchers.any());
    }

    @Test
    @DisplayName("Deve basear 'realizadas' do grafico semanal em AulaAluno tambem")
    void obterDesempenhoSemanalUsaAulaAlunoParaRealizadas() {
        // Given
        Mockito.when(aulaAlunoRepository.countByStatusAndAula_DataAulaBetween(
                        ArgumentMatchers.eq("REALIZADA"), ArgumentMatchers.any(LocalDate.class), ArgumentMatchers.any(LocalDate.class)))
                .thenReturn(2L);
        Mockito.when(aulaAlunoRepository.countFaltasNoPeriodo(ArgumentMatchers.any(LocalDate.class), ArgumentMatchers.any(LocalDate.class)))
                .thenReturn(1L);

        // When
        java.util.List<DesempenhoMensalResponseDto> resultado = service.obterDesempenho("semanal");

        // Then
        Assertions.assertEquals(8, resultado.size());
        for (DesempenhoMensalResponseDto item : resultado) {
            Assertions.assertEquals(2L, item.getAulasRealizadas());
            Assertions.assertEquals(1L, item.getAulasCanceladas());
        }

        Mockito.verify(aulaRepository, Mockito.never())
                .countByDataAulaBetweenAndMarcadaTrue(ArgumentMatchers.any(), ArgumentMatchers.any());
    }

    @Test
    @DisplayName("Deve calcular os KPIs do dashboard combinando as contagens dos repositorios")
    void obterKpisCalculaKpisCombinandoRepositorios() {
        // Given
        Turma turma = new Turma(Turma.DiaSemana.SEGUNDA, LocalTime.of(8, 0), 60, 10, true);
        turma.setId(1);

        Mockito.when(alunoRepository.countByAtivoTrue()).thenReturn(50L);
        Mockito.when(alunoRepository.countByDataCadastroBetween(ArgumentMatchers.any(), ArgumentMatchers.any())).thenReturn(4L);
        Mockito.when(aulaRepository.countByDataAulaBetweenAndMarcadaTrue(ArgumentMatchers.any(), ArgumentMatchers.any())).thenReturn(12L);
        Mockito.when(aulaRepository.countByDataAulaBetweenAndMarcadaFalse(ArgumentMatchers.any(), ArgumentMatchers.any())).thenReturn(2L);
        Mockito.when(aulaRepository.countDistinctTurmaByDataAulaBetweenAndMarcadaTrue(ArgumentMatchers.any(), ArgumentMatchers.any())).thenReturn(3L);
        Mockito.when(aulaRepository.findAllByDataAulaBetween(ArgumentMatchers.any(), ArgumentMatchers.any())).thenReturn(List.of());
        Mockito.when(alunoTurmaRepository.countMatriculadosPorTurma()).thenReturn(List.<Object[]>of(new Object[]{1, 8L}));
        Mockito.when(turmaRepository.findTurmasByAtivaTrue()).thenReturn(List.of(turma));
        Mockito.when(alunoPlanoRepository.countAtivosNaData(ArgumentMatchers.any())).thenReturn(10L);
        Mockito.when(alunoPlanoRepository.countByAtivoFalseAndDataFimBetween(ArgumentMatchers.any(), ArgumentMatchers.any())).thenReturn(2L);

        // When
        DashboardKpisResponseDto resultado = service.obterKpis();

        // Then
        Assertions.assertEquals(50L, resultado.getTotalAlunos());
        Assertions.assertEquals(4L, resultado.getNovosAlunosMes());
        Assertions.assertEquals(14L, resultado.getAulasSemana());
        Assertions.assertEquals(2L, resultado.getAulasCanceladasSemana());
        Assertions.assertEquals(12L, resultado.getAulasProgramadasSemana());
        Assertions.assertEquals(3L, resultado.getTurmasAgendadasSemana());
        Assertions.assertEquals(0.8, resultado.getTaxaOcupacao(), 0.0001); // 8 matriculados / 10 vagas
        Assertions.assertEquals(0.2, resultado.getTaxaSaidaMes(), 0.0001); // 2 desmatriculados / 10 ativos
        Assertions.assertEquals(0.8, resultado.getTaxaRetencao(), 0.0001);
    }

    @Test
    @DisplayName("Deve ignorar turmas sem capacidade maxima no calculo da taxa de ocupacao")
    void obterKpisIgnoraTurmaSemCapacidadeNaTaxaDeOcupacao() {
        // Given
        Turma turmaSemCapacidade = new Turma(Turma.DiaSemana.SEGUNDA, LocalTime.of(8, 0), 60, 0, true);
        turmaSemCapacidade.setId(1);
        turmaSemCapacidade.setCapacidadeMax(null);

        Mockito.when(alunoRepository.countByAtivoTrue()).thenReturn(0L);
        Mockito.when(alunoRepository.countByDataCadastroBetween(ArgumentMatchers.any(), ArgumentMatchers.any())).thenReturn(0L);
        Mockito.when(aulaRepository.countByDataAulaBetweenAndMarcadaTrue(ArgumentMatchers.any(), ArgumentMatchers.any())).thenReturn(0L);
        Mockito.when(aulaRepository.countByDataAulaBetweenAndMarcadaFalse(ArgumentMatchers.any(), ArgumentMatchers.any())).thenReturn(0L);
        Mockito.when(aulaRepository.countDistinctTurmaByDataAulaBetweenAndMarcadaTrue(ArgumentMatchers.any(), ArgumentMatchers.any())).thenReturn(0L);
        Mockito.when(aulaRepository.findAllByDataAulaBetween(ArgumentMatchers.any(), ArgumentMatchers.any())).thenReturn(List.of());
        Mockito.when(alunoTurmaRepository.countMatriculadosPorTurma()).thenReturn(List.of());
        Mockito.when(turmaRepository.findTurmasByAtivaTrue()).thenReturn(List.of(turmaSemCapacidade));
        Mockito.when(alunoPlanoRepository.countAtivosNaData(ArgumentMatchers.any())).thenReturn(0L);
        Mockito.when(alunoPlanoRepository.countByAtivoFalseAndDataFimBetween(ArgumentMatchers.any(), ArgumentMatchers.any())).thenReturn(0L);

        // When
        DashboardKpisResponseDto resultado = service.obterKpis();

        // Then
        Assertions.assertEquals(0.0, resultado.getTaxaOcupacao(), 0.0001);
        Assertions.assertEquals(0.0, resultado.getTaxaSaidaMes(), 0.0001); // sem ativos no inicio do mes
    }

    @Test
    @DisplayName("Deve contar como turma realizada apenas aula marcada cujo horario ja encerrou")
    void obterKpisContaTurmaRealizadaApenasQuandoAulaJaEncerrou() {
        // Given
        Turma turma = new Turma(Turma.DiaSemana.SEGUNDA, LocalTime.of(0, 0), 10, 10, true);
        turma.setId(7);

        Aula aulaEncerrada = new Aula();
        aulaEncerrada.setMarcada(true);
        aulaEncerrada.setTurma(turma);
        aulaEncerrada.setDataAula(LocalDate.now().minusDays(1));

        Aula aulaNaoMarcada = new Aula();
        aulaNaoMarcada.setMarcada(false);
        aulaNaoMarcada.setTurma(turma);
        aulaNaoMarcada.setDataAula(LocalDate.now().minusDays(1));

        Aula aulaSemTurma = new Aula();
        aulaSemTurma.setMarcada(true);
        aulaSemTurma.setTurma(null);
        aulaSemTurma.setDataAula(LocalDate.now().minusDays(1));

        Mockito.when(alunoRepository.countByAtivoTrue()).thenReturn(0L);
        Mockito.when(alunoRepository.countByDataCadastroBetween(ArgumentMatchers.any(), ArgumentMatchers.any())).thenReturn(0L);
        Mockito.when(aulaRepository.countByDataAulaBetweenAndMarcadaTrue(ArgumentMatchers.any(), ArgumentMatchers.any())).thenReturn(0L);
        Mockito.when(aulaRepository.countByDataAulaBetweenAndMarcadaFalse(ArgumentMatchers.any(), ArgumentMatchers.any())).thenReturn(0L);
        Mockito.when(aulaRepository.countDistinctTurmaByDataAulaBetweenAndMarcadaTrue(ArgumentMatchers.any(), ArgumentMatchers.any())).thenReturn(0L);
        Mockito.when(aulaRepository.findAllByDataAulaBetween(ArgumentMatchers.any(), ArgumentMatchers.any()))
                .thenReturn(List.of(aulaEncerrada, aulaNaoMarcada, aulaSemTurma));
        Mockito.when(alunoTurmaRepository.countMatriculadosPorTurma()).thenReturn(List.of());
        Mockito.when(turmaRepository.findTurmasByAtivaTrue()).thenReturn(List.of());
        Mockito.when(alunoPlanoRepository.countAtivosNaData(ArgumentMatchers.any())).thenReturn(0L);
        Mockito.when(alunoPlanoRepository.countByAtivoFalseAndDataFimBetween(ArgumentMatchers.any(), ArgumentMatchers.any())).thenReturn(0L);

        // When
        DashboardKpisResponseDto resultado = service.obterKpis();

        // Then
        Assertions.assertEquals(1L, resultado.getTurmasRealizadasSemana());
    }

    @Test
    @DisplayName("Deve mapear os alunos recentes respeitando o limite informado")
    void obterAlunosRecentesRespeitaLimite() {
        // Given
        Plano plano = new Plano();
        plano.setNome("Plano Básico");
        plano.setFrequenciaSemanal(2);

        AlunoPlano alunoPlanoAtivo = new AlunoPlano();
        alunoPlanoAtivo.setAtivo(true);
        alunoPlanoAtivo.setPlano(plano);

        Aluno aluno1 = new Aluno();
        aluno1.setId(1);
        aluno1.setNome("Maria");
        aluno1.setTelefone("11999990000");
        aluno1.setDataCadastro(LocalDate.now());
        aluno1.setAlunoPlanos(List.of(alunoPlanoAtivo));

        Aluno aluno2 = new Aluno();
        aluno2.setId(2);
        aluno2.setNome("João");
        aluno2.setAlunoPlanos(List.of());

        Mockito.when(alunoRepository.findAllByOrderByDataCadastroDesc(PageRequest.of(0, 1)))
                .thenReturn(List.of(aluno1));

        // When
        List<AlunoRecenteResponseDto> resultado = service.obterAlunosRecentes(1);

        // Then
        Assertions.assertEquals(1, resultado.size());
        Assertions.assertEquals("Maria", resultado.get(0).getNome());
        Assertions.assertEquals("Plano Básico", resultado.get(0).getNomePlano());
        Assertions.assertEquals(2, resultado.get(0).getFrequenciaSemanal());
    }

    @Test
    @DisplayName("Deve mapear aluno recente sem plano ativo com nome e frequencia nulos")
    void obterAlunosRecentesSemPlanoAtivoRetornaCamposNulos() {
        // Given
        Aluno aluno = new Aluno();
        aluno.setId(3);
        aluno.setNome("Pedro");
        aluno.setAlunoPlanos(List.of());

        Mockito.when(alunoRepository.findAllByOrderByDataCadastroDesc(PageRequest.of(0, 5)))
                .thenReturn(List.of(aluno));

        // When
        List<AlunoRecenteResponseDto> resultado = service.obterAlunosRecentes(5);

        // Then
        Assertions.assertEquals(1, resultado.size());
        Assertions.assertNull(resultado.get(0).getNomePlano());
        Assertions.assertNull(resultado.get(0).getFrequenciaSemanal());
    }

    @Test
    @DisplayName("Deve listar as aulas de hoje mapeando turma e professor")
    void obterAulasHojeMapeiaTurmaEProfessor() {
        // Given
        Professor professor = new Professor(1, "Carlos", "11988887777", true, "carlos@email.com");
        Turma turma = new Turma(Turma.DiaSemana.SEGUNDA, LocalTime.of(9, 0), 60, 10, true);
        turma.setId(2);

        Aula aula = new Aula();
        aula.setId(1);
        aula.setTurma(turma);
        aula.setProfessor(professor);
        aula.setAlunos(List.of());

        Mockito.when(aulaRepository.findAllByDataAulaAndMarcadaTrue(ArgumentMatchers.any())).thenReturn(List.of(aula));

        // When
        List<AulaHojeResponseDto> resultado = service.obterAulasHoje("hoje");

        // Then
        Assertions.assertEquals(1, resultado.size());
        AulaHojeResponseDto dto = resultado.get(0);
        Assertions.assertEquals(2, dto.getTurmaId());
        Assertions.assertEquals(LocalTime.of(9, 0), dto.getHoraInicio());
        Assertions.assertEquals("Carlos", dto.getProfessorNome());
        Assertions.assertEquals("SEGUNDA", dto.getTurmaDiaSemana());
        Assertions.assertEquals(0L, dto.getTotalAlunos());

        Mockito.verify(aulaRepository, Mockito.never()).findAllByDataAulaBetweenAndMarcadaTrue(ArgumentMatchers.any(), ArgumentMatchers.any());
    }

    @Test
    @DisplayName("Deve listar as aulas da semana quando o periodo pedido for semana")
    void obterAulasHojeComPeriodoSemanaUsaIntervaloDaSemana() {
        // Given
        Mockito.when(aulaRepository.findAllByDataAulaBetweenAndMarcadaTrue(ArgumentMatchers.any(), ArgumentMatchers.any())).thenReturn(List.of());

        // When
        List<AulaHojeResponseDto> resultado = service.obterAulasHoje("semana");

        // Then
        Assertions.assertTrue(resultado.isEmpty());
        Mockito.verify(aulaRepository, Mockito.never()).findAllByDataAulaAndMarcadaTrue(ArgumentMatchers.any());
    }

    @Test
    @DisplayName("Deve mapear aula sem turma e sem professor com campos nulos")
    void obterAulasHojeComAulaSemTurmaEProfessorRetornaCamposNulos() {
        // Given
        Aula aula = new Aula();
        aula.setId(9);
        aula.setTurma(null);
        aula.setProfessor(null);
        aula.setAlunos(null);

        Mockito.when(aulaRepository.findAllByDataAulaAndMarcadaTrue(ArgumentMatchers.any())).thenReturn(List.of(aula));

        // When
        List<AulaHojeResponseDto> resultado = service.obterAulasHoje("hoje");

        // Then
        AulaHojeResponseDto dto = resultado.get(0);
        Assertions.assertNull(dto.getTurmaId());
        Assertions.assertNull(dto.getHoraInicio());
        Assertions.assertNull(dto.getProfessorNome());
        Assertions.assertNull(dto.getTurmaDiaSemana());
        Assertions.assertEquals(0L, dto.getTotalAlunos());
    }

    @Test
    @DisplayName("Deve calcular variacao de novos alunos e taxa de saida do mes")
    void obterMetricasAlunosCalculaVariacaoETaxaDeSaida() {
        // Given
        YearMonth mes = YearMonth.of(2026, 11);

        Mockito.when(alunoRepository.countByDataCadastroBetween(mes.atDay(1), mes.atEndOfMonth())).thenReturn(10L);
        Mockito.when(alunoRepository.countByDataCadastroBetween(mes.minusMonths(1).atDay(1), mes.minusMonths(1).atEndOfMonth())).thenReturn(6L);
        Mockito.when(alunoPlanoRepository.countByAtivoFalseAndDataFimBetween(mes.atDay(1), mes.atEndOfMonth())).thenReturn(4L);
        Mockito.when(alunoPlanoRepository.countByAtivoFalseAndDataFimBetween(mes.minusMonths(1).atDay(1), mes.minusMonths(1).atEndOfMonth())).thenReturn(2L);
        Mockito.when(aulaAlunoRepository.countAguardandoReagendamento()).thenReturn(7L);
        Mockito.when(alunoPlanoRepository.countAtivosNaData(mes.atDay(1))).thenReturn(20L);

        // When
        MetricasAlunoResponseDto resultado = service.obterMetricasAlunos(mes);

        // Then
        Assertions.assertEquals(10L, resultado.getNovosAlunos());
        Assertions.assertEquals(4L, resultado.getVariacaoNovosAlunos());
        Assertions.assertEquals(4L, resultado.getDesmatriculados());
        Assertions.assertEquals(2L, resultado.getVariacaoDesmatriculados());
        Assertions.assertEquals(7L, resultado.getParaReagendamento());
        Assertions.assertEquals(0.2, resultado.getTaxaSaida(), 0.0001);
    }

    @Test
    @DisplayName("Deve retornar taxa de saida zero quando nao havia alunos ativos no inicio do mes")
    void obterMetricasAlunosSemAtivosNoInicioDoMesRetornaTaxaDeSaidaZero() {
        // Given
        YearMonth mes = YearMonth.of(2026, 11);

        Mockito.when(alunoRepository.countByDataCadastroBetween(ArgumentMatchers.any(), ArgumentMatchers.any())).thenReturn(0L);
        Mockito.when(alunoPlanoRepository.countByAtivoFalseAndDataFimBetween(ArgumentMatchers.any(), ArgumentMatchers.any())).thenReturn(0L);
        Mockito.when(aulaAlunoRepository.countAguardandoReagendamento()).thenReturn(0L);
        Mockito.when(alunoPlanoRepository.countAtivosNaData(ArgumentMatchers.any())).thenReturn(0L);

        // When
        MetricasAlunoResponseDto resultado = service.obterMetricasAlunos(mes);

        // Then
        Assertions.assertEquals(0.0, resultado.getTaxaSaida(), 0.0001);
    }
}
