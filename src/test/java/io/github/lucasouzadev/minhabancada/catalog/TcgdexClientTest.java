package io.github.lucasouzadev.minhabancada.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import io.github.lucasouzadev.minhabancada.pricing.PriceSource;
import io.github.lucasouzadev.minhabancada.pricing.TcgdexPricingParser;
import io.github.lucasouzadev.minhabancada.web.UpstreamException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class TcgdexClientTest {

    private MockRestServiceServer server;
    private TcgdexClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://api.tcgdex.test/v2/en");
        server = MockRestServiceServer.bindTo(builder).build();
        client = new TcgdexClient(builder.build(), new TcgdexPricingParser());
    }

    @Test
    void converteACartaEOsPrecos() {
        server.expect(requestTo("https://api.tcgdex.test/v2/en/cards/swsh3-136"))
                .andRespond(withSuccess("""
                        {
                          "id": "swsh3-136", "localId": "136", "name": "Furret", "rarity": "Uncommon",
                          "image": "https://assets.tcgdex.net/en/swsh/swsh3/136",
                          "set": { "id": "swsh3", "name": "Darkness Ablaze" },
                          "pricing": { "cardmarket": { "unit": "EUR", "trend": 0.08 } }
                        }
                        """, MediaType.APPLICATION_JSON));

        TcgdexCard card = client.fetchCard("swsh3-136").orElseThrow();

        assertThat(card.name()).isEqualTo("Furret");
        assertThat(card.setName()).isEqualTo("Darkness Ablaze");
        assertThat(card.imageUrl()).isEqualTo("https://assets.tcgdex.net/en/swsh/swsh3/136/high.webp");
        assertThat(card.prices()).extracting(p -> p.source()).containsOnly(PriceSource.CARDMARKET);
        server.verify();
    }

    @Test
    void cartaInexistenteViraVazio() {
        server.expect(requestTo("https://api.tcgdex.test/v2/en/cards/nao-existe")).andRespond(withResourceNotFound());

        assertThat(client.fetchCard("nao-existe")).isEmpty();
    }

    @Test
    void falhaDaTcgdexViraUpstreamException() {
        server.expect(requestTo("https://api.tcgdex.test/v2/en/cards/swsh3-136")).andRespond(withServerError());

        assertThatThrownBy(() -> client.fetchCard("swsh3-136")).isInstanceOf(UpstreamException.class);
    }

    @Test
    void buscaPorNome() {
        server.expect(requestTo("https://api.tcgdex.test/v2/en/cards?name=furret"))
                .andRespond(withSuccess("""
                        [ { "id": "swsh3-136", "localId": "136", "name": "Furret",
                            "image": "https://assets.tcgdex.net/en/swsh/swsh3/136" },
                          { "id": "x-1", "localId": "1", "name": "Furret" } ]
                        """, MediaType.APPLICATION_JSON));

        assertThat(client.search("furret"))
                .extracting(CardSummary::id, CardSummary::imageUrl)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("swsh3-136", "https://assets.tcgdex.net/en/swsh/swsh3/136/high.webp"),
                        org.assertj.core.groups.Tuple.tuple("x-1", null));
    }
}
