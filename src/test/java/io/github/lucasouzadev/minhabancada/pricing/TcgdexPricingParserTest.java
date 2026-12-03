package io.github.lucasouzadev.minhabancada.pricing;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.lucasouzadev.minhabancada.collection.CardFinish;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class TcgdexPricingParserTest {

    private final TcgdexPricingParser parser = new TcgdexPricingParser();
    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void leCardmarketETcgplayer() {
        JsonNode pricing = json.readTree("""
                {
                  "cardmarket": {
                    "updated": "2026-12-02T00:42:15.000Z", "unit": "EUR",
                    "avg": 0.12, "low": 0.02, "trend": 0.085,
                    "avg-holo": 0.3, "trend-holo": 0.25
                  },
                  "tcgplayer": {
                    "updated": "2026-12-02T20:07:54.000Z", "unit": "USD",
                    "normal":  { "lowPrice": 0.02, "midPrice": 0.17, "marketPrice": 0.09 },
                    "reverse-holofoil": { "midPrice": 0.4 }
                  }
                }
                """);

        List<PriceQuote> quotes = parser.parse(pricing);

        assertThat(quotes).containsExactlyInAnyOrder(
                new PriceQuote(PriceSource.CARDMARKET, CardFinish.NORMAL, "EUR", new BigDecimal("0.09")),
                new PriceQuote(PriceSource.CARDMARKET, CardFinish.HOLO, "EUR", new BigDecimal("0.09")),
                new PriceQuote(PriceSource.CARDMARKET, CardFinish.REVERSE_HOLO, "EUR", new BigDecimal("0.25")),
                new PriceQuote(PriceSource.TCGPLAYER, CardFinish.NORMAL, "USD", new BigDecimal("0.09")),
                new PriceQuote(PriceSource.TCGPLAYER, CardFinish.REVERSE_HOLO, "USD", new BigDecimal("0.40")));
    }

    @Test
    void aceitaOsNomesCurtosDasVariantes() {
        JsonNode pricing = json.readTree("""
                { "tcgplayer": { "unit": "USD", "holo": { "marketPrice": 12.5 }, "reverse": { "marketPrice": 3 } } }
                """);

        assertThat(parser.parse(pricing)).containsExactlyInAnyOrder(
                new PriceQuote(PriceSource.TCGPLAYER, CardFinish.HOLO, "USD", new BigDecimal("12.50")),
                new PriceQuote(PriceSource.TCGPLAYER, CardFinish.REVERSE_HOLO, "USD", new BigDecimal("3.00")));
    }

    @Test
    void semPrecoNaoGeraNada() {
        assertThat(parser.parse(json.readTree("null"))).isEmpty();
        assertThat(parser.parse(json.readTree("{}"))).isEmpty();
        assertThat(parser.parse(json.readTree("{\"cardmarket\": {\"trend\": 0, \"avg\": null}}"))).isEmpty();
    }

    @Test
    void usaMoedaPadraoQuandoUnitNaoVemComoCodigo() {
        JsonNode pricing = json.readTree("{\"cardmarket\": {\"unit\": 1, \"trend\": 2}}");

        assertThat(parser.parse(pricing)).extracting(PriceQuote::currency).containsOnly("EUR");
    }
}
