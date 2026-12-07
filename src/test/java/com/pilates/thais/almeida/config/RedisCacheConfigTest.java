package com.pilates.thais.almeida.config;

import com.pilates.thais.almeida.dto.dashboard.AlunoRecenteResponseDto;
import com.pilates.thais.almeida.dto.dashboard.DashboardAlertaResponseDto;
import com.pilates.thais.almeida.dto.dashboard.DashboardKpisResponseDto;
import com.pilates.thais.almeida.dto.dashboard.DesempenhoMensalResponseDto;
import com.pilates.thais.almeida.dto.dashboard.MetricasAlunoResponseDto;
import com.pilates.thais.almeida.dto.dashboard.MetricasAulaResponseDto;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/** Grava e le de volta, com a configuracao real do cache, cada resposta que o dashboard guarda no Redis. */
class RedisCacheConfigTest {

    private void gravaELeDeVolta(String cache, Object valor) {
        RedisCacheManager manager = new RedisCacheConfig().redisCacheManager(mock(RedisConnectionFactory.class));
        manager.afterPropertiesSet();
        SerializationPair<Object> par = manager.getCacheConfigurations().get(cache).getValueSerializationPair();

        Object lido = par.read(par.write(valor));

        assertThat(lido).hasSameClassAs(valor);
        assertThat(lido).usingRecursiveComparison().isEqualTo(valor);
    }

    @Test
    void alunosRecentesComDataDeCadastro() {
        List<AlunoRecenteResponseDto> alunos = new ArrayList<>();
        alunos.add(new AlunoRecenteResponseDto(1, "Aluno Teste", "11900000000", "Mensal", 2, LocalDate.of(2026, 12, 7)));
        gravaELeDeVolta("dashboardAlunosRecentes", alunos);
    }

    @Test
    void kpis() {
        DashboardKpisResponseDto kpis = new DashboardKpisResponseDto();
        kpis.setTotalAlunos(10L);
        kpis.setTaxaOcupacao(55.5);
        gravaELeDeVolta("dashboardKpis", kpis);
    }

    @Test
    void alertas() {
        gravaELeDeVolta("dashboardAlertas", new DashboardAlertaResponseDto(1L, 2L, 3L, 4L, 5L));
    }

    @Test
    void desempenho() {
        List<DesempenhoMensalResponseDto> meses = new ArrayList<>();
        DesempenhoMensalResponseDto mes = new DesempenhoMensalResponseDto();
        mes.setPeriodo("Dez");
        mes.setAulasRealizadas(8L);
        meses.add(mes);
        gravaELeDeVolta("dashboardDesempenho", meses);
    }

    @Test
    void metricasDeAlunos() {
        MetricasAlunoResponseDto metricas = new MetricasAlunoResponseDto();
        metricas.setNovosAlunos(3L);
        gravaELeDeVolta("dashboardMetricasAlunos", metricas);
    }

    @Test
    void metricasDeAulas() {
        MetricasAulaResponseDto metricas = new MetricasAulaResponseDto();
        metricas.setAulasCanceladas(2L);
        gravaELeDeVolta("dashboardMetricasAulas", metricas);
    }
}
