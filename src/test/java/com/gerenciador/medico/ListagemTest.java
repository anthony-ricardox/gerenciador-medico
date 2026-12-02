package com.gerenciador.medico;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;

// Usa os dados de exemplo num banco H2 separado ("listagem"),
// assim sabemos exatamente quantos registros cada listagem deve devolver.
@SpringBootTest(properties = {
        "app.dados-de-exemplo=true",
        "spring.datasource.url=jdbc:h2:mem:listagem;MODE=MySQL;DB_CLOSE_DELAY=-1"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ListagemTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void listagemSemParametrosTrazAPrimeiraPaginaCom10() throws Exception {
        mockMvc.perform(get("/api/pacientes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(6)))
                .andExpect(jsonPath("$.page.size").value(10));

        mockMvc.perform(get("/api/medicos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(5)));

        // são 11 agendamentos: a primeira página mostra 10 e o total avisa que existem 11
        mockMvc.perform(get("/api/agendamentos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(10)))
                .andExpect(jsonPath("$.page.totalElements").value(11));

        mockMvc.perform(get("/api/agendamentos?size=50"))
                .andExpect(jsonPath("$.content", hasSize(11)));
    }

    @Test
    void swaggerNaoPedeMaisOCampoPageable() throws Exception {
        String docs = mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        // antes aparecia um parâmetro obrigatório "pageable" com sort = ["string"], que dava 400;
        // com @ParameterObject viram page, size e sort separados e opcionais
        assertThat(docs).doesNotContain("\"name\":\"pageable\"");
        List<Boolean> obrigatorios = JsonPath.read(docs,
                "$.paths['/api/pacientes'].get.parameters[?(@.name in ['page','size','sort'])].required");
        assertThat(obrigatorios).hasSize(3).containsOnly(false);
    }
}
