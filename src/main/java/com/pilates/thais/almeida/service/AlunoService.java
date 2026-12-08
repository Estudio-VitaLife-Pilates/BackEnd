package com.pilates.thais.almeida.service;

import com.pilates.thais.almeida.dto.endereco.EnderecoDto;
import com.pilates.thais.almeida.entity.*;
import com.pilates.thais.almeida.exceptions.*;
import com.pilates.thais.almeida.mapper.AlunoMapper;
import com.pilates.thais.almeida.repository.*;
import org.springframework.stereotype.Service;
import com.pilates.thais.almeida.strategy.CalculoVigenciaPlanoStrategy;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

@Service
public class AlunoService {

    private final AlunoRepository alunoRepository;
    private final PlanoRepository planoRepository;
    private final AlunoPlanoRepository alunoPlanoRepository;
    private final CalculoVigenciaPlanoStrategy calculoVigenciaPlanoStrategy;
    private final AlunoTurmaRepository alunoTurmaRepository;
    private final AulaAlunoRepository aulaAlunoRepository;
    private final EnderecoRepository enderecoRepository;

    public AlunoService(AlunoRepository alunoRepository, PlanoRepository planoRepository,
                        AlunoPlanoRepository alunoPlanoRepository,
                        CalculoVigenciaPlanoStrategy calculoVigenciaPlanoStrategy,
                        AlunoTurmaRepository alunoTurmaRepository,
                        AulaAlunoRepository aulaAlunoRepository,
                        EnderecoRepository enderecoRepository) {
        this.alunoRepository = alunoRepository;
        this.planoRepository = planoRepository;
        this.alunoPlanoRepository = alunoPlanoRepository;
        this.calculoVigenciaPlanoStrategy = calculoVigenciaPlanoStrategy;
        this.alunoTurmaRepository = alunoTurmaRepository;
        this.aulaAlunoRepository = aulaAlunoRepository;
        this.enderecoRepository = enderecoRepository;
    }

    public List<Aluno> obterTodos(){
        return alunoRepository.findAll();
    }

    public Aluno obterPorId(Integer id){
        return alunoRepository.findById(id)
                .orElseThrow(() -> new AlunoNaoEncontrado(""));
    }

    public List<Aluno> buscarPorNome(String nome){
        return alunoRepository.findAllByNomeContainingIgnoreCase(nome);
    }

    public Aluno criar(Aluno aluno){
        if(alunoRepository.existsAlunoByEmail(aluno.getEmail())){
            throw new CadastroAlunoConflitoEmail("Aluno com este email já existe");
        }
        vincularEndereco(aluno, aluno.getEndereco());
        return alunoRepository.save(aluno);
    }

    public Aluno associarPlano(Integer idAluno, Integer idPlano){
        Aluno aluno = alunoRepository.findById(idAluno)
                .orElseThrow(() -> new AlunoNaoEncontrado(""));

        Plano plano = planoRepository.findById(idPlano)
                .orElseThrow(() -> new PlanoNaoEncontrado(""));

        boolean jaTemEstePlanoAtivo = alunoPlanoRepository
                .findByAtivoIsTrueAndAluno_Id(idAluno)
                .stream()
                .anyMatch(ap -> ap.getPlano().getId().equals(idPlano));

        if (jaTemEstePlanoAtivo) {
            throw new RuntimeException(
                    aluno.getNome() + " já está vinculado(a) ao plano \"" + plano.getNome() + "\"."
            );
        }

        AlunoPlano alunoPlano = new AlunoPlano();

        alunoPlano.setAluno(aluno);
        alunoPlano.setPlano(plano);
        LocalDate dataInicio = LocalDate.now();

        alunoPlano.setDataInicio(dataInicio);
        alunoPlano.setDataFim(calculoVigenciaPlanoStrategy.calcularDataFim(dataInicio, plano));
        alunoPlano.setAtivo(true);

        alunoPlanoRepository.save(alunoPlano);

        return alunoRepository.findById(idAluno)
                .orElseThrow(() -> new AlunoNaoEncontrado(""));
    }

    public void desativarPlano(Integer idAluno, Integer idPlano, Integer idAlunoPlano){
        AlunoPlano alunoPlano = alunoPlanoRepository.findByIdAndAluno_IdAndPlano_Id(idAlunoPlano, idAluno, idPlano)
                .orElseThrow(() -> new AlunoPlanoNaoEncontrado(""));

        alunoPlano.setAtivo(false);
        LocalDate hoje = LocalDate.now();
        if (alunoPlano.getDataFim() == null || alunoPlano.getDataFim().isAfter(hoje)) {
            alunoPlano.setDataFim(hoje);
        }

        alunoPlanoRepository.save(alunoPlano);
    }

    public void reativarPlano(Integer idAluno, Integer idPlano, Integer idAlunoPlano){
        AlunoPlano alunoPlano = alunoPlanoRepository.findByIdAndAluno_IdAndPlano_Id(idAlunoPlano, idAluno, idPlano)
                .orElseThrow(() -> new AlunoPlanoNaoEncontrado(""));

        alunoPlano.setAtivo(true);

        alunoPlanoRepository.save(alunoPlano);
    }

    public Aluno editar(Aluno aluno, Integer id){
        Aluno alunoBD = alunoRepository.findById(id)
                .orElseThrow(() -> new AlunoNaoEncontrado(""));

        aluno.setId(alunoBD.getId());
        aluno.setDataCadastro(alunoBD.getDataCadastro());
        aluno.setAtivo(alunoBD.getAtivo());
        aluno.setAlunoPlanos(alunoBD.getAlunoPlanos());
        atualizarEndereco(alunoBD, aluno.getEndereco());
        aluno.setEndereco(alunoBD.getEndereco());

        return alunoRepository.save(aluno);
    }

    private void vincularEndereco(Aluno aluno, Endereco endereco) {
        if (endereco == null) {
            aluno.setEndereco(null);
            return;
        }
        endereco.setAluno(aluno);
        aluno.setEndereco(endereco);
    }

    private void atualizarEndereco(Aluno alunoBD, Endereco novoEndereco) {
        if (novoEndereco == null) {
            if (alunoBD.getEndereco() != null) {
                enderecoRepository.delete(alunoBD.getEndereco());
                alunoBD.setEndereco(null);
            }
            return;
        }

        Endereco enderecoAtual = alunoBD.getEndereco();
        if (enderecoAtual == null) {
            novoEndereco.setAluno(alunoBD);
            alunoBD.setEndereco(novoEndereco);
            return;
        }

        enderecoAtual.setCep(novoEndereco.getCep());
        enderecoAtual.setLogradouro(novoEndereco.getLogradouro());
        enderecoAtual.setBairro(novoEndereco.getBairro());
        enderecoAtual.setCidade(novoEndereco.getCidade());
        enderecoAtual.setEstado(novoEndereco.getEstado());
        enderecoAtual.setNumero(novoEndereco.getNumero());
        enderecoAtual.setComplemento(novoEndereco.getComplemento());
    }

    public void deletarPorId(Integer id){
        alunoRepository.deleteById(id);
    }

    public void inativarPorId(Integer id){

        Aluno aluno=alunoRepository.findById(id).orElseThrow
                (()->new AlunoNaoEncontrado("Aluno não encontrado"));
        aluno.setAtivo(false);
        alunoRepository.save(aluno);

        List<AlunoTurma> matriculas = alunoTurmaRepository.findByAlunoIdAndAtivoTrue(id);
        for (AlunoTurma matricula : matriculas) {
            matricula.setAtivo(false);
            alunoTurmaRepository.save(matricula);
        }

        List<AlunoPlano> planos = alunoPlanoRepository.findByAtivoIsTrueAndAluno_Id(id);
        LocalDate hoje = LocalDate.now();
        for (AlunoPlano alunoPlano : planos) {
            alunoPlano.setAtivo(false);
            if (alunoPlano.getDataFim() == null || alunoPlano.getDataFim().isAfter(hoje)) {
                alunoPlano.setDataFim(hoje);
            }
            alunoPlanoRepository.save(alunoPlano);
        }

        List<AulaAluno> aulasDoAluno = aulaAlunoRepository.findByAluno_IdOrderByAula_DataAulaAsc(id);
        for (AulaAluno aulaAluno : aulasDoAluno) {
            boolean futuraOuHoje = !aulaAluno.getAula().getDataAula().isBefore(LocalDate.now());
            boolean aindaAtiva = "AGENDADO".equals(aulaAluno.getStatus()) || "REPOSICAO".equals(aulaAluno.getStatus());

            if (futuraOuHoje && aindaAtiva) {
                aulaAluno.setStatus("CANCELADA");
                aulaAlunoRepository.save(aulaAluno);
            }
        }
    }

    public void reativarPorId(Integer id) {
        Aluno aluno = alunoRepository.findById(id)
                .orElseThrow(() -> new AlunoNaoEncontrado("Aluno não encontrado"));
        aluno.setAtivo(true);
        alunoRepository.save(aluno);
    }
    public Page<Aluno> obterTodosPaginado(Pageable pageable) {
        return alunoRepository.findAll(pageable);
    }

    public com.pilates.thais.almeida.dto.aluno.AlunoContagemResponseDto obterContagem() {
        long ativos = alunoRepository.countByAtivoTrue();
        long inativos = alunoRepository.countByAtivoFalse();
        return new com.pilates.thais.almeida.dto.aluno.AlunoContagemResponseDto(ativos + inativos, ativos, inativos);
    }

    public Page<Aluno> obterTodosPaginado(String busca, String status, List<Integer> idsAguardandoReagendamento, Pageable pageable) {
        Specification<Aluno> especificacao = Specification.where((Specification<Aluno>) null);

        if (busca != null && !busca.isBlank()) {
            String termo = busca.toLowerCase();
            especificacao = especificacao.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("nome")), "%" + termo + "%"),
                    cb.like(root.get("telefone"), "%" + busca + "%")
            ));
        }

        if ("ATIVO".equalsIgnoreCase(status)) {
            especificacao = especificacao.and((root, query, cb) -> cb.isTrue(root.get("ativo")));
        } else if ("INATIVO".equalsIgnoreCase(status)) {
            especificacao = especificacao.and((root, query, cb) -> cb.isFalse(root.get("ativo")));
        } else if ("AGUARDANDO_REAGENDAMENTO".equalsIgnoreCase(status)) {
            List<Integer> ids = (idsAguardandoReagendamento == null || idsAguardandoReagendamento.isEmpty())
                    ? List.of(-1)
                    : idsAguardandoReagendamento;
            especificacao = especificacao.and((root, query, cb) -> root.get("id").in(ids));
        }

        return alunoRepository.findAll(especificacao, pageable);
    }
}
