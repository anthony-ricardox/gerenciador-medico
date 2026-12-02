package com.gerenciador.medico;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import com.gerenciador.medico.config.DadosDeExemplo;

// Liga os dados de exemplo num banco H2 SEPARADO ("exemplo"),
// para eles não se misturarem com os dados dos outros testes.
@SpringBootTest(properties = {
        "app.dados-de-exemplo=true",
        "spring.datasource.url=jdbc:h2:mem:exemplo;MODE=MySQL;DB_CLOSE_DELAY=-1"
})
@ActiveProfiles("test")
class DadosDeExemploTest {

    @Autowired
    private DadosDeExemplo dadosDeExemplo;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void carregaAoSubirESoUmaVez() throws Exception {
        // a aplicação já subiu, então os dados de exemplo já rodaram
        conferirQuantidades();

        // rodar de novo não pode duplicar nada
        dadosDeExemplo.run(null);
        conferirQuantidades();
    }

    @Test
    void historicoEStatusVariados() {
        assertThat(contar("select count(*) from agendamento where status = 'REALIZADO'")).isEqualTo(3);
        assertThat(contar("select count(*) from agendamento where status = 'FALTOU'")).isEqualTo(1);
        assertThat(contar("select count(*) from agendamento where status = 'CANCELADO'")).isEqualTo(1);
        assertThat(contar("select count(*) from agendamento where status = 'CONFIRMADO'")).isEqualTo(2);
        assertThat(contar("select count(*) from agendamento where status = 'AGENDADO'")).isEqualTo(4);
        assertThat(contar("select count(*) from exame where status = 'REALIZADO'")).isEqualTo(2);
        assertThat(contar("select count(*) from exame where status = 'SOLICITADO'")).isEqualTo(1);
        assertThat(contar("select count(*) from exame where status = 'CANCELADO'")).isEqualTo(1);
        assertThat(contar("select count(*) from paciente where convenio_id is null")).isEqualTo(1);
    }

    private void conferirQuantidades() {
        assertThat(contar("select count(*) from especialidade")).isEqualTo(5);
        assertThat(contar("select count(*) from convenio")).isEqualTo(5);
        assertThat(contar("select count(*) from medico")).isEqualTo(5);
        assertThat(contar("select count(*) from paciente")).isEqualTo(6);
        assertThat(contar("select count(*) from prontuario")).isEqualTo(6);
        assertThat(contar("select count(*) from consulta")).isEqualTo(3);
        assertThat(contar("select count(*) from exame")).isEqualTo(4);
        assertThat(contar("select count(*) from agendamento")).isEqualTo(11);
    }

    private long contar(String sql) {
        return jdbc.queryForObject(sql, Long.class);
    }
}
