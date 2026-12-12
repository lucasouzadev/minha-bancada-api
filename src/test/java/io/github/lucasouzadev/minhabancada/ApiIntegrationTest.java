package io.github.lucasouzadev.minhabancada;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.lucasouzadev.minhabancada.catalog.TcgdexCard;
import io.github.lucasouzadev.minhabancada.catalog.TcgdexClient;
import io.github.lucasouzadev.minhabancada.collection.CardFinish;
import io.github.lucasouzadev.minhabancada.pricing.PriceQuote;
import io.github.lucasouzadev.minhabancada.pricing.PriceSource;
import io.github.lucasouzadev.minhabancada.security.AdminKeyFilter;
import io.github.lucasouzadev.minhabancada.support.MutableClock;
import io.github.lucasouzadev.minhabancada.support.PostgresIntegrationTest;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Fluxo completo pela API HTTP, com banco de verdade e a TCGdex simulada. */
@AutoConfigureMockMvc
class ApiIntegrationTest extends PostgresIntegrationTest {

    private static final MutableClock CLOCK = new MutableClock(Instant.parse("2026-12-01T12:00:00Z"));

    @TestConfiguration
    static class Clocks {
        @Bean
        @Primary
        Clock testClock() {
            return CLOCK;
        }

        /** Este teste cobre o domínio, então todo pedido já vai com a chave de admin. */
        @Bean
        MockMvcBuilderCustomizer adminKeyEmTodoPedido() {
            return builder -> builder.defaultRequest(get("/").header(AdminKeyFilter.HEADER, ADMIN_KEY));
        }
    }

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @MockitoBean TcgdexClient tcgdex;

    private final JsonMapper json = JsonMapper.builder().build();

    @BeforeEach
    void cleanDatabase() {
        jdbc.execute("truncate price_snapshot, collection_item, deck_box_tag, deck_box, catalog_card cascade");
        CLOCK.set(Instant.parse("2026-12-01T12:00:00Z"));
    }

    @Test
    void cadastraCartaGuardaNaCaixaEAcompanhaOValor() throws Exception {
        given(tcgdex.fetchCard("sv3pt5-6")).willReturn(Optional.of(charizard("40.00")));

        // caixa de deck com as medidas de uma caixa do minha_bancada
        mvc.perform(post("/api/deck-boxes").contentType(MediaType.APPLICATION_JSON).content("""
                        { "slug": "deck-fogo", "name": "Deck de Fogo", "widthMm": 80, "heightMm": 95,
                          "depthMm": 70, "finish": "SATIN", "openMode": "BOOK", "innerColor": "#aa2200",
                          "tags": ["fogo", "standard"], "published": true }
                        """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/deck-boxes/deck-fogo"))
                .andExpect(jsonPath("$.tissueColor").value("#f2f2f2"));
        String boxId = read(mvc.perform(get("/api/deck-boxes/deck-fogo")).andReturn().getResponse().getContentAsString())
                .get("id").asString();

        // carta nova: busca no catálogo da TCGdex e guarda
        String itemId = read(mvc.perform(post("/api/collection").contentType(MediaType.APPLICATION_JSON).content("""
                        { "cardId": "sv3pt5-6", "quantity": 2, "condition": "NEAR_MINT",
                          "language": "pt", "finish": "HOLO" }
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.card.name").value("Charizard ex"))
                .andExpect(jsonPath("$.deckBoxId").doesNotExist())
                .andReturn().getResponse().getContentAsString()).get("id").asString();

        mvc.perform(put("/api/deck-boxes/deck-fogo/cards/" + itemId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deckBoxId").value(boxId));
        mvc.perform(get("/api/deck-boxes/deck-fogo/cards")).andExpect(jsonPath("$", hasSize(1)));

        // dois dias de preços
        mvc.perform(post("/api/prices/refresh"))
                .andExpect(jsonPath("$.updated").value(1));
        CLOCK.set(Instant.parse("2026-12-02T12:00:00Z"));
        given(tcgdex.fetchCard("sv3pt5-6")).willReturn(Optional.of(charizard("45.50")));
        mvc.perform(post("/api/prices/refresh"));

        mvc.perform(get("/api/cards/sv3pt5-6/prices").param("from", "2026-12-01"))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].amount").value(40.00))
                .andExpect(jsonPath("$[1].amount").value(45.50));

        // o valor usa o preço mais recente e multiplica pela quantidade
        mvc.perform(get("/api/deck-boxes/deck-fogo/value"))
                .andExpect(jsonPath("$.copies").value(2))
                .andExpect(jsonPath("$.totals[0].source").value("CARDMARKET"))
                .andExpect(jsonPath("$.totals[0].amount").value(91.00))
                .andExpect(jsonPath("$.totals[0].pricedOn").value("2026-12-02"));

        // tirar da caixa não tira da coleção
        mvc.perform(delete("/api/deck-boxes/deck-fogo/cards/" + itemId)).andExpect(status().isOk());
        mvc.perform(get("/api/collection").param("loose", "true")).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/api/collection/value")).andExpect(jsonPath("$.totals[0].amount").value(91.00));
    }

    @Test
    void rodarDuasVezesNoMesmoDiaAtualizaEmVezDeDuplicar() throws Exception {
        given(tcgdex.fetchCard("sv3pt5-6")).willReturn(Optional.of(charizard("40.00")));
        addCharizard();

        mvc.perform(post("/api/prices/refresh"));
        given(tcgdex.fetchCard("sv3pt5-6")).willReturn(Optional.of(charizard("41.00")));
        mvc.perform(post("/api/prices/refresh"));

        mvc.perform(get("/api/cards/sv3pt5-6/prices"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].amount").value(41.00));
    }

    @Test
    void falhaNumaCartaNaoParaAsOutras() throws Exception {
        given(tcgdex.fetchCard("sv3pt5-6")).willReturn(Optional.of(charizard("40.00")));
        addCharizard();
        given(tcgdex.fetchCard(anyString())).willThrow(new RuntimeException("fora do ar"));

        mvc.perform(post("/api/prices/refresh"))
                .andExpect(jsonPath("$.cards").value(1))
                .andExpect(jsonPath("$.failed").value(1));
    }

    @Test
    void falhaParcialPreservaHistoricoEAtualizaAsOutrasCartas() throws Exception {
        given(tcgdex.fetchCard("sv3pt5-6")).willReturn(Optional.of(charizard("40.00")));
        given(tcgdex.fetchCard("sample-second")).willReturn(Optional.of(new TcgdexCard(
                "sample-second", "2", "Second card", "sample", "Sample", null, null,
                List.of(new PriceQuote(PriceSource.TCGPLAYER, CardFinish.NORMAL, "USD", new BigDecimal("5.00"))))));
        addCharizard();
        mvc.perform(post("/api/collection").contentType(MediaType.APPLICATION_JSON).content("""
                { "cardId": "sample-second", "quantity": 1, "condition": "MINT", "language": "en", "finish": "NORMAL" }
                """)).andExpect(status().isCreated());
        mvc.perform(post("/api/prices/refresh")).andExpect(jsonPath("$.updated").value(2));

        CLOCK.set(Instant.parse("2026-12-02T12:00:00Z"));
        given(tcgdex.fetchCard("sv3pt5-6")).willThrow(new RuntimeException("upstream unavailable"));
        mvc.perform(post("/api/prices/refresh"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cards").value(2))
                .andExpect(jsonPath("$.updated").value(1))
                .andExpect(jsonPath("$.failed").value(1));
        mvc.perform(get("/api/cards/sv3pt5-6/prices").param("from", "2026-12-01"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].amount").value(40.00));
        mvc.perform(get("/api/cards/sample-second/prices").param("from", "2026-12-01"))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[1].amount").value(5.00));
    }

    @Test
    void validaEntradaEDevolveProblemDetail() throws Exception {
        mvc.perform(post("/api/collection").contentType(MediaType.APPLICATION_JSON).content("""
                        { "cardId": "x", "quantity": 0, "condition": "NEAR_MINT", "language": "Português", "finish": "HOLO" }
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Dados inválidos"))
                .andExpect(jsonPath("$.campos.quantity").exists())
                .andExpect(jsonPath("$.campos.language").exists());
    }

    @Test
    void cartaQueNaoExisteNaTcgdexDa404() throws Exception {
        given(tcgdex.fetchCard("nao-existe")).willReturn(Optional.empty());

        mvc.perform(post("/api/collection").contentType(MediaType.APPLICATION_JSON).content("""
                        { "cardId": "nao-existe", "quantity": 1, "condition": "MINT", "language": "en", "finish": "NORMAL" }
                        """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("A carta nao-existe não existe na TCGdex"));
    }

    @Test
    void slugRepetidoDa409() throws Exception {
        String body = """
                { "slug": "deck-agua", "name": "Água", "widthMm": 80, "heightMm": 95, "depthMm": 70 }
                """;
        mvc.perform(post("/api/deck-boxes").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/deck-boxes").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void apagarCaixaDeixaAsCartasSoltas() throws Exception {
        given(tcgdex.fetchCard("sv3pt5-6")).willReturn(Optional.of(charizard("40.00")));
        mvc.perform(post("/api/deck-boxes").contentType(MediaType.APPLICATION_JSON).content("""
                { "slug": "deck-velho", "name": "Velho", "widthMm": 80, "heightMm": 95, "depthMm": 70 }
                """));
        String itemId = addCharizard();
        mvc.perform(put("/api/deck-boxes/deck-velho/cards/" + itemId)).andExpect(status().isOk());

        mvc.perform(delete("/api/deck-boxes/deck-velho")).andExpect(status().isNoContent());

        mvc.perform(get("/api/collection/" + itemId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deckBoxId").doesNotExist());
    }

    @Test
    void publicaADocumentacaoOpenApiEOHealth() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/collection']").exists())
                .andExpect(jsonPath("$.paths['/api/deck-boxes/{slug}/value']").exists());
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    @Test
    void temUmaSondaLeveParaManterAApiAcordada() throws Exception {
        // a Action "Manter acordada" chama esta rota; ela não consulta o banco, então o Neon pode dormir
        mvc.perform(get("/actuator/health/liveness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    private String addCharizard() throws Exception {
        return read(mvc.perform(post("/api/collection").contentType(MediaType.APPLICATION_JSON).content("""
                        { "cardId": "sv3pt5-6", "quantity": 1, "condition": "MINT", "language": "en", "finish": "HOLO" }
                        """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString()).get("id").asString();
    }

    private static TcgdexCard charizard(String holoEur) {
        return new TcgdexCard("sv3pt5-6", "6", "Charizard ex", "sv3pt5", "151", "Double Rare", null,
                List.of(new PriceQuote(PriceSource.CARDMARKET, CardFinish.HOLO, "EUR", new BigDecimal(holoEur))));
    }

    private JsonNode read(String body) {
        return json.readTree(body);
    }
}
