package com.pilates.thais.almeida.mapper;

import com.pilates.thais.almeida.dto.aluno.AlunoDetailsResponseDto;
import com.pilates.thais.almeida.dto.aluno.AlunoRequestDto;
import com.pilates.thais.almeida.dto.aluno.AlunoResponseDto;
import com.pilates.thais.almeida.dto.endereco.EnderecoDto;
import com.pilates.thais.almeida.entity.Aluno;
import com.pilates.thais.almeida.entity.AlunoPlano;
import com.pilates.thais.almeida.entity.Endereco;
import com.pilates.thais.almeida.entity.Plano;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AlunoMapperTest {

    private Aluno criarAlunoCompleto() {
        Aluno aluno = new Aluno();
        aluno.setId(1);
        aluno.setNome("Maria Silva");
        aluno.setCpf("12345678900");
        aluno.setEmail("maria@email.com");
        aluno.setAtivo(true);
        aluno.setDataCadastro(LocalDate.of(2026, 1, 10));
        aluno.setDataNascimento(LocalDate.of(1990, 5, 20));
        aluno.setTelefone("11999998888");
        aluno.setFichaAnamnese("Sem restrições");

        Endereco endereco = new Endereco();
        endereco.setCep("01000-000");
        endereco.setLogradouro("Rua A");
        endereco.setBairro("Centro");
        endereco.setCidade("São Paulo");
        endereco.setEstado("SP");
        endereco.setNumero("100");
        endereco.setComplemento("Apto 1");
        aluno.setEndereco(endereco);

        return aluno;
    }

    private AlunoPlano criarAlunoPlano(boolean ativo) {
        Plano plano = new Plano();
        plano.setId(10);
        plano.setNome("Plano Básico");
        plano.setFrequenciaSemanal(2);
        plano.setValidadeDias(30);
        plano.setValorMensal(150.0);

        AlunoPlano alunoPlano = new AlunoPlano();
        alunoPlano.setId(5);
        alunoPlano.setPlano(plano);
        alunoPlano.setDataInicio(LocalDate.of(2026, 1, 1));
        alunoPlano.setDataFim(LocalDate.of(2026, 2, 1));
        alunoPlano.setAtivo(ativo);
        return alunoPlano;
    }

    @Test
    @DisplayName("toResponse deve preencher dados basicos, endereco e vencimento do plano ativo")
    void toResponseDeveMapearAlunoComPlanoAtivo() {
        Aluno aluno = criarAlunoCompleto();
        aluno.setAlunoPlanos(List.of(criarAlunoPlano(false), criarAlunoPlano(true)));

        AlunoResponseDto dto = AlunoMapper.toResponse(aluno);

        assertEquals(1, dto.getId());
        assertEquals("Maria Silva", dto.getNome());
        assertEquals("12345678900", dto.getCpf());
        assertEquals("maria@email.com", dto.getEmail());
        assertTrue(dto.getAtivo());
        assertEquals(LocalDate.of(2026, 1, 10), dto.getDataCadastro());
        assertEquals(LocalDate.of(1990, 5, 20), dto.getDataNascimento());
        assertEquals("11999998888", dto.getTelefone());
        assertEquals("Sem restrições", dto.getFichaAnamnese());
        assertNotNull(dto.getEndereco());
        assertEquals("01000-000", dto.getEndereco().getCep());
        assertEquals("Rua A", dto.getEndereco().getLogradouro());
        assertEquals("Centro", dto.getEndereco().getBairro());
        assertEquals("São Paulo", dto.getEndereco().getCidade());
        assertEquals("SP", dto.getEndereco().getEstado());
        assertEquals("100", dto.getEndereco().getNumero());
        assertEquals("Apto 1", dto.getEndereco().getComplemento());
        assertEquals(LocalDate.of(2026, 2, 1), dto.getVencimentoPlanoAtivo());
    }

    @Test
    @DisplayName("toResponse deve retornar vencimento nulo quando nao ha plano ativo")
    void toResponseSemPlanoAtivoRetornaVencimentoNulo() {
        Aluno aluno = criarAlunoCompleto();
        aluno.setAlunoPlanos(List.of(criarAlunoPlano(false)));

        AlunoResponseDto dto = AlunoMapper.toResponse(aluno);

        assertNull(dto.getVencimentoPlanoAtivo());
    }

    @Test
    @DisplayName("toResponse deve mapear endereco nulo como nulo")
    void toResponseComAlunoSemEnderecoRetornaEnderecoNulo() {
        Aluno aluno = criarAlunoCompleto();
        aluno.setEndereco(null);
        aluno.setAlunoPlanos(List.of());

        AlunoResponseDto dto = AlunoMapper.toResponse(aluno);

        assertNull(dto.getEndereco());
    }

    @Test
    @DisplayName("toResponse(List) deve mapear uma lista de alunos")
    void toResponseListaDeveMapearTodosOsAlunos() {
        Aluno a1 = criarAlunoCompleto();
        a1.setAlunoPlanos(List.of());
        Aluno a2 = criarAlunoCompleto();
        a2.setId(2);
        a2.setAlunoPlanos(List.of());

        List<AlunoResponseDto> dtos = AlunoMapper.toResponse(List.of(a1, a2));

        assertEquals(2, dtos.size());
        assertEquals(1, dtos.get(0).getId());
        assertEquals(2, dtos.get(1).getId());
    }

    @Test
    @DisplayName("toResponseDetails deve mapear os planos do aluno")
    void toResponseDetailsDeveMapearPlanos() {
        Aluno aluno = criarAlunoCompleto();
        aluno.setAlunoPlanos(List.of(criarAlunoPlano(true)));

        AlunoDetailsResponseDto dto = AlunoMapper.toResponseDetails(aluno);

        assertEquals(1, dto.getPlanos().size());
        AlunoDetailsResponseDto.AlunoPlanoResponseDto planoDto = dto.getPlanos().get(0);
        assertEquals(10, planoDto.getIdPlano());
        assertEquals(5, planoDto.getIdAlunoPlano());
        assertEquals("Plano Básico", planoDto.getNome());
        assertEquals(2, planoDto.getFrequenciaSemanal());
        assertEquals(30, planoDto.getValidadeDias());
        assertEquals(150.0, planoDto.getValorMensal());
        assertEquals(LocalDate.of(2026, 1, 1), planoDto.getDataInicio());
        assertEquals(LocalDate.of(2026, 2, 1), planoDto.getDataFim());
        assertTrue(planoDto.getAtivo());
    }

    @Test
    @DisplayName("toResponseDetails(List) deve mapear uma lista de alunos")
    void toResponseDetailsListaDeveMapearTodosOsAlunos() {
        Aluno a1 = criarAlunoCompleto();
        a1.setAlunoPlanos(List.of());

        List<AlunoDetailsResponseDto> dtos = AlunoMapper.toResponseDetails(List.of(a1));

        assertEquals(1, dtos.size());
    }

    @Test
    @DisplayName("toEntity deve converter o DTO de requisicao em entidade, com endereco")
    void toEntityDeveMapearRequestComEndereco() {
        AlunoRequestDto request = new AlunoRequestDto();
        request.setNome("João");
        request.setCpf("00011122233");
        request.setEmail("joao@email.com");
        request.setTelefone("11988887777");
        request.setDataNascimento(LocalDate.of(1995, 3, 15));
        request.setFichaAnamnese("Nenhuma restrição");

        EnderecoDto enderecoDto = new EnderecoDto();
        enderecoDto.setCep("02000-000");
        enderecoDto.setLogradouro("Rua B");
        request.setEndereco(enderecoDto);

        Aluno aluno = AlunoMapper.toEntity(request);

        assertEquals("João", aluno.getNome());
        assertTrue(aluno.getAtivo());
        assertEquals("00011122233", aluno.getCpf());
        assertEquals("joao@email.com", aluno.getEmail());
        assertEquals("11988887777", aluno.getTelefone());
        assertEquals(LocalDate.now(), aluno.getDataCadastro());
        assertEquals(LocalDate.of(1995, 3, 15), aluno.getDataNascimento());
        assertEquals("Nenhuma restrição", aluno.getFichaAnamnese());
        assertNotNull(aluno.getEndereco());
        assertEquals("02000-000", aluno.getEndereco().getCep());
        assertEquals("Rua B", aluno.getEndereco().getLogradouro());
        assertSame(aluno, aluno.getEndereco().getAluno());
    }

    @Test
    @DisplayName("toEntity deve tratar endereco totalmente vazio como nulo")
    void toEntityComEnderecoVazioRetornaEnderecoNulo() {
        AlunoRequestDto request = new AlunoRequestDto();
        request.setNome("Ana");
        request.setEndereco(new EnderecoDto());

        Aluno aluno = AlunoMapper.toEntity(request);

        assertNull(aluno.getEndereco());
    }

    @Test
    @DisplayName("toEntity deve tratar endereco nulo como nulo")
    void toEntityComEnderecoNuloRetornaEnderecoNulo() {
        AlunoRequestDto request = new AlunoRequestDto();
        request.setNome("Ana");
        request.setEndereco(null);

        Aluno aluno = AlunoMapper.toEntity(request);

        assertNull(aluno.getEndereco());
    }

    @Test
    @DisplayName("isEnderecoVazio deve considerar vazio quando todos os campos sao nulos ou em branco")
    void isEnderecoVazioDeveDetectarCamposEmBranco() {
        EnderecoDto dto = new EnderecoDto();
        dto.setCep("   ");

        assertTrue(AlunoMapper.isEnderecoVazio(dto));
    }

    @Test
    @DisplayName("isEnderecoVazio deve considerar preenchido quando ao menos um campo tem valor")
    void isEnderecoVazioDeveDetectarCampoPreenchido() {
        EnderecoDto dto = new EnderecoDto();
        dto.setNumero("123");

        assertFalse(AlunoMapper.isEnderecoVazio(dto));
    }
}
