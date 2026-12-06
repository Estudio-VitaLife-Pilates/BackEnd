package com.pilates.thais.almeida.service;

import com.pilates.thais.almeida.entity.*;
import com.pilates.thais.almeida.exceptions.AlunoNaoEncontrado;
import com.pilates.thais.almeida.exceptions.AulaNaoEncontrada;
import com.pilates.thais.almeida.exceptions.ProfessorNaoEncontrado;
import com.pilates.thais.almeida.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
public class AulaService {

    private final AulaRepository aulaRepository;
    private final TurmaRepository turmaRepository;
    private final ProfessorRepository professorRepository;
    private final AulaAlunoRepository aulaAlunoRepository;
    private final AlunoRepository alunoRepository;

    public AulaService(AulaRepository aulaRepository, TurmaRepository turmaRepository, ProfessorRepository professorRepository, AulaAlunoRepository aulaAlunoRepository, AlunoRepository alunoRepository) {
        this.aulaRepository = aulaRepository;
        this.turmaRepository = turmaRepository;
        this.professorRepository = professorRepository;
        this.aulaAlunoRepository = aulaAlunoRepository;
        this.alunoRepository = alunoRepository;
    }

    public List<Aula> obterTodas() {
        return aulaRepository.findAll();
    }

    public Aula obterPorId(Integer id) {
        return aulaRepository.findById(id)
                .orElseThrow(() -> new AulaNaoEncontrada("Aula não encontrada"));
    }

    public List<Aula> buscarPorData(LocalDate data) {
        return aulaRepository.findAllByDataAula(data);
    }

    public Aula criarAula(Integer turmaId, Integer professorId, Aula aula) {
        Turma turma = turmaRepository.findById(turmaId)
                .orElseThrow(() -> new RuntimeException("Turma não encontrada"));

        Professor professor = professorRepository.findById(professorId)
                .orElseThrow(() -> new RuntimeException("Professor não encontrado"));

        aula.setTurma(turma);
        aula.setProfessor(professor);
        aula.setMarcada(true);

        return aulaRepository.save(aula);
    }

    public Aula criarAula(Integer turmaId, Integer professorId, LocalDate dia, Aluno aluno) {
        Turma turma = turmaRepository.findById(turmaId)
                .orElseThrow(() -> new RuntimeException("Turma não encontrada"));

        Professor professor = professorRepository.findById(professorId)
                .orElseThrow(() -> new RuntimeException("Professor não encontrado"));

        Aula aula = new Aula();

        aula.setTurma(turma);
        aula.setProfessor(professor);
        aula.setDataAula(dia);
        aula.setMarcada(true);

        // criando aulaaluno - precisa fazer para o outro metodo tb ok kk precisa pensar dps talvez precisa dar uma mudada nos testes afs vei
        AulaAluno aulaAluno = new AulaAluno();

        aulaAluno.setAula(aula);
        aulaAluno.setAluno(aluno);
        aulaAluno.setAulaOrigem(aula);

        Aula aulaSaved = aulaRepository.save(aula);
        aulaAlunoRepository.save(aulaAluno);
        return aulaSaved;
    }


    public Aula editarAula(Integer id, Aula aula) {
        Optional<Aula> aulaExistente = aulaRepository.findById(id);

        if (aulaExistente.isPresent()) {
            Aula aulaBD = aulaExistente.get();
            aula.setId(aulaBD.getId());

            return aulaRepository.save(aula);
        }

        throw new AulaNaoEncontrada("Aula não encontrada");
    }

    public void deletarAula(Integer id) {
        aulaRepository.deleteById(id);
    }
    public void vincularAlunoAAulaExistente(Aula aula, Aluno aluno) {
        if (aulaAlunoRepository.existsByAula_IdAndAluno_Id(aula.getId(), aluno.getId())) {
            return;
        }

        AulaAluno aulaAluno = new AulaAluno();
        aulaAluno.setAula(aula);
        aulaAluno.setAluno(aluno);
        aulaAluno.setAulaOrigem(aula);

        aulaAlunoRepository.save(aulaAluno);
    }

    public void desativarAula(Integer id) {
        Aula aula = aulaRepository.findById(id)
                .orElseThrow(() -> new AulaNaoEncontrada("Aula não encontrada"));

        aula.setMarcada(false);

        aulaRepository.save(aula);
    }

    public void reativarAula(Integer id) {
        Aula aula = aulaRepository.findById(id)
                .orElseThrow(() -> new AulaNaoEncontrada("Aula não encontrada"));

        aula.setMarcada(true);

        aulaRepository.save(aula);
    }

    public Aula trocarProfessor(
            Integer idAula,
            Integer idProfessor
    ){
        Aula aula = aulaRepository.findById(idAula)
                .orElseThrow(() -> new AulaNaoEncontrada("Aula não encontrada"));

        Professor professor = professorRepository.findById(idProfessor)
                .orElseThrow(() -> new ProfessorNaoEncontrado("Professor não encontrado"));

        aula.setProfessor(professor);

        return aulaRepository.save(aula);
    }
    public Aula buscarProximaAulaDaTurma(Integer turmaId) {
        return aulaRepository
                .findFirstByTurma_IdAndDataAulaGreaterThanEqualOrderByDataAulaAsc(turmaId, LocalDate.now())
                .orElse(null);
    }
    public List<Aula> listarProximasAulasDaTurma(Integer turmaId) {
        return aulaRepository.findAllByDataAulaAfterAndTurma_Id(LocalDate.now().minusDays(1), turmaId)
                .stream()
                .sorted(Comparator.comparing(Aula::getDataAula))
                .toList();
    }

    public List<Aula> listarAulasAnterioresDaTurma(Integer turmaId) {
        return aulaRepository.findAllByDataAulaBeforeAndTurma_IdOrderByDataAulaDesc(LocalDate.now(), turmaId);
    }
    public Aula buscarOuCriarProximaAulaDaTurma(Integer turmaId) {
        Aula aulaExistente = buscarProximaAulaDaTurma(turmaId);
        if (aulaExistente != null) {
            return aulaExistente;
        }

        Turma turma = turmaRepository.findById(turmaId)
                .orElseThrow(() -> new RuntimeException("Turma nao encontrada"));

        LocalDate proximaData = proximaDataDaTurma(turma, LocalDate.now());

        Aula novaAula = new Aula();
        novaAula.setTurma(turma);
        novaAula.setProfessor(turma.getProfessor());
        novaAula.setDataAula(proximaData);
        novaAula.setMarcada(true);

        return aulaRepository.save(novaAula);
    }

    private LocalDate proximaDataDaTurma(Turma turma, LocalDate dataReferencia) {
        DayOfWeek diaSemanaTurma = paraDayOfWeek(turma.getDiaSemana());
        LocalDate dia = dataReferencia;

        while (!dia.getDayOfWeek().equals(diaSemanaTurma)) {
            dia = dia.plusDays(1);
        }

        return dia;
    }

    private DayOfWeek paraDayOfWeek(Turma.DiaSemana diaSemana) {
        return DayOfWeek.of(diaSemana.ordinal() + 1);
    }

    public List<AulaAluno> listarAlunosDaAula(Integer aulaId) {
        return aulaAlunoRepository.findByAula_Id(aulaId);
    }

    public void removerAlunoDaAula(Integer aulaAlunoId) {
        aulaAlunoRepository.deleteById(aulaAlunoId);
    }
    public List<AulaAluno> listarAulasDoAluno(Integer alunoId) {
        return aulaAlunoRepository.findByAluno_IdOrderByAula_DataAulaAsc(alunoId);
    }

    public Page<AulaAluno> listarAulasDoAlunoPaginado(Integer alunoId, Pageable pageable) {
        return aulaAlunoRepository.findByAluno_Id(alunoId, pageable);
    }
    public Integer vagasDisponiveisNaAula(Integer aulaId) {
        Aula aula = aulaRepository.findById(aulaId)
                .orElseThrow(() -> new AulaNaoEncontrada("Aula não encontrada"));
        Integer ocupantes = aulaAlunoRepository.countOcupantesAtivosDaAula(aulaId);
        return aula.getTurma().getCapacidadeMax() - ocupantes;
    }

    public void cancelarAulaDoAluno(Integer aulaAlunoId) {
        AulaAluno aulaAluno = aulaAlunoRepository.findById(aulaAlunoId)
                .orElseThrow(() -> new AulaNaoEncontrada("Registro de aula não encontrado"));
        aulaAluno.setStatus("CANCELADA");
        aulaAlunoRepository.save(aulaAluno);
    }

    public List<Integer> listarAlunosAguardandoReagendamento() {
        return aulaAlunoRepository.findAlunoIdsAguardandoReagendamento();
    }

    public int sincronizarPresencas() {
        return aulaAlunoRepository.marcarAgendadosPassadosComoRealizados(LocalDate.now());
    }

    public void marcarFaltaDoAluno(Integer aulaAlunoId) {
        AulaAluno aulaAluno = aulaAlunoRepository.findById(aulaAlunoId)
                .orElseThrow(() -> new AulaNaoEncontrada("Registro de aula não encontrado"));
        aulaAluno.setStatus("AUSENTE");
        aulaAlunoRepository.save(aulaAluno);
    }

    public AulaAluno registrarReposicao(Integer aulaDestinoId, Integer aulaOrigemId, Integer alunoId) {
        if (aulaDestinoId.equals(aulaOrigemId)) {
            throw new RuntimeException("A aula de destino não pode ser a mesma que a aula de origem.");
        }

        Aula aulaDestino = aulaRepository.findById(aulaDestinoId)
                .orElseThrow(() -> new AulaNaoEncontrada("Aula de destino não encontrada"));
        Aula aulaOrigem = aulaRepository.findById(aulaOrigemId)
                .orElseThrow(() -> new AulaNaoEncontrada("Aula de origem não encontrada"));
        Aluno aluno = alunoRepository.findById(alunoId)
                .orElseThrow(() -> new AlunoNaoEncontrado("Aluno não encontrado"));
        Integer ocupantes = aulaAlunoRepository.countOcupantesAtivosDaAula(aulaDestinoId);
        if (ocupantes >= aulaDestino.getTurma().getCapacidadeMax()) {
            throw new RuntimeException("Turma de destino está sem vagas para essa data.");
        }
        boolean jaConfirmadoNaAulaDestino = aulaAlunoRepository
                .findByAula_IdAndAluno_Id(aulaDestinoId, alunoId)
                .filter(aa -> !"CANCELADA".equals(aa.getStatus()))
                .isPresent();
        if (jaConfirmadoNaAulaDestino) {
            throw new RuntimeException("Aluno já está confirmado nessa aula.");
        }


        AulaAluno aulaAlunoOrigem = aulaAlunoRepository.findByAula_IdAndAluno_Id(aulaOrigemId, alunoId)
                .orElseThrow(() -> new RuntimeException("Essa aula de origem não pertence ao aluno informado."));
        aulaAlunoOrigem.setStatus("CANCELADA");
        aulaAlunoRepository.save(aulaAlunoOrigem);

        AulaAluno aulaAluno = new AulaAluno();
        aulaAluno.setAula(aulaDestino);
        aulaAluno.setAluno(aluno);
        aulaAluno.setAulaOrigem(aulaOrigem);
        aulaAluno.setStatus("REPOSICAO");

        return aulaAlunoRepository.save(aulaAluno);
    }
}