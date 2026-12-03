package io.github.lucasouzadev.minhabancada.catalog;

import io.github.lucasouzadev.minhabancada.pricing.TcgdexPricingParser;
import io.github.lucasouzadev.minhabancada.web.UpstreamException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;

/**
 * Cliente da API pública da TCGdex (https://tcgdex.dev). Não precisa de chave.
 * Uma chamada traz os dados da carta e os preços do Cardmarket e do TCGplayer.
 */
@Component
public class TcgdexClient {

    private final RestClient http;
    private final TcgdexPricingParser pricingParser;

    public TcgdexClient(@Qualifier("tcgdexRestClient") RestClient http, TcgdexPricingParser pricingParser) {
        this.http = http;
        this.pricingParser = pricingParser;
    }

    public Optional<TcgdexCard> fetchCard(String cardId) {
        JsonNode json;
        try {
            json = http.get().uri("/cards/{id}", cardId).retrieve().body(JsonNode.class);
        } catch (HttpClientErrorException ex) {
            if (ex.getStatusCode() == HttpStatus.NOT_FOUND) return Optional.empty();
            throw new UpstreamException("A TCGdex recusou a busca da carta " + cardId, ex);
        } catch (RestClientException ex) {
            throw new UpstreamException("Não consegui falar com a TCGdex agora", ex);
        }
        if (json == null || !json.hasNonNull("id")) return Optional.empty();

        JsonNode set = json.path("set");
        return Optional.of(new TcgdexCard(
                json.get("id").asString(),
                text(json, "localId"),
                text(json, "name"),
                text(set, "id"),
                text(set, "name"),
                text(json, "rarity"),
                image(text(json, "image")),
                pricingParser.parse(json.path("pricing"))));
    }

    public List<CardSummary> search(String name) {
        JsonNode json;
        try {
            json = http.get()
                    .uri(b -> b.path("/cards").queryParam("name", name).build())
                    .retrieve().body(JsonNode.class);
        } catch (RestClientException ex) {
            throw new UpstreamException("Não consegui buscar cartas na TCGdex agora", ex);
        }
        List<CardSummary> out = new ArrayList<>();
        if (json != null && json.isArray()) {
            for (JsonNode c : json) {
                out.add(new CardSummary(text(c, "id"), text(c, "localId"), text(c, "name"), image(text(c, "image"))));
            }
        }
        return out;
    }

    private static String text(JsonNode node, String field) {
        JsonNode v = node.path(field);
        return v.isValueNode() && !v.isNull() ? v.asString() : null;
    }

    /** A TCGdex devolve a base da imagem; o arquivo em alta fica em {base}/high.webp. */
    private static String image(String base) {
        return base == null ? null : base + "/high.webp";
    }
}
