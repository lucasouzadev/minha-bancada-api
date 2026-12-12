package io.github.lucasouzadev.minhabancada.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.lucasouzadev.minhabancada.support.PostgresIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

/** A chave de admin protege a gravação e deixa a leitura aberta, na aplicação inteira. */
@AutoConfigureMockMvc
class AdminKeyIntegrationTest extends PostgresIntegrationTest {

    private static final String CAIXA = """
            { "slug": "deck-raio", "name": "Raio", "widthMm": 80, "heightMm": 95, "depthMm": 70 }
            """;

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void cleanDatabase() {
        jdbc.execute("truncate price_snapshot, collection_item, deck_box_tag, deck_box, catalog_card cascade");
    }

    @Test
    void gravarSemChaveDa401ENaoGravaNada() throws Exception {
        mvc.perform(post("/api/deck-boxes").contentType(MediaType.APPLICATION_JSON).content(CAIXA))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "ApiKey header=\"X-Admin-Key\""))
                .andExpect(jsonPath("$.title").value("Chave de admin inválida"));

        assertThat(jdbc.queryForObject("select count(*) from deck_box", Integer.class)).isZero();
    }

    @Test
    void chaveErradaDa401() throws Exception {
        mvc.perform(post("/api/prices/refresh").header(AdminKeyFilter.HEADER, "chute"))
                .andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/deck-boxes/qualquer").header(AdminKeyFilter.HEADER, ADMIN_KEY + "x"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void comAChaveGravaELeituraNaoPedeChave() throws Exception {
        mvc.perform(post("/api/deck-boxes").header(AdminKeyFilter.HEADER, ADMIN_KEY)
                        .contentType(MediaType.APPLICATION_JSON).content(CAIXA))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/deck-boxes/deck-raio")).andExpect(status().isNotFound());
        mvc.perform(get("/api/deck-boxes/deck-raio").header(AdminKeyFilter.HEADER, ADMIN_KEY))
                .andExpect(status().isOk());
        mvc.perform(get("/api/collection")).andExpect(status().isOk());
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    @Test
    void preflightDoNavegadorPassaSemChave() throws Exception {
        mvc.perform(options("/api/deck-boxes")
                        .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, AdminKeyFilter.HEADER))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5173"));
    }

    @Test
    void conferirAChave() throws Exception {
        mvc.perform(post("/api/admin/check").header(AdminKeyFilter.HEADER, ADMIN_KEY)).andExpect(status().isNoContent());
        mvc.perform(post("/api/admin/check").header(AdminKeyFilter.HEADER, "chute")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/admin/check")).andExpect(status().isUnauthorized());
    }

    @Test
    void chaveErradaVoltaComCorsParaOFrenteSaberQueEraAChave() throws Exception {
        mvc.perform(post("/api/admin/check")
                        .header(HttpHeaders.ORIGIN, "https://caixas-3d.vercel.app")
                        .header(AdminKeyFilter.HEADER, "chute"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "https://caixas-3d.vercel.app"));
    }

    @Test
    void previasDaVercelPodemChamarEOutrosSitesNao() throws Exception {
        String previa = "https://caixas-3d-git-claude-cartas-api-lucasouzadevs-projects.vercel.app";
        mvc.perform(options("/api/collection/1")
                        .header(HttpHeaders.ORIGIN, previa)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "PUT")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "content-type," + AdminKeyFilter.HEADER))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, previa));

        mvc.perform(get("/api/deck-boxes").header(HttpHeaders.ORIGIN, previa))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, previa));

        mvc.perform(options("/api/deck-boxes")
                        .header(HttpHeaders.ORIGIN, "https://outro-site.example")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isForbidden());
    }

    @Test
    void documentacaoMarcaAsRotasQueGravam() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath("$.components.securitySchemes.adminKey.name").value("X-Admin-Key"))
                .andExpect(jsonPath("$.paths['/api/deck-boxes'].post.security[0].adminKey").exists())
                .andExpect(jsonPath("$.paths['/api/deck-boxes'].get.security[0].adminKey").exists())
                .andExpect(jsonPath("$.paths['/api/deck-boxes'].get.security[1]").isEmpty());
    }
}
