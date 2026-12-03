package io.github.lucasouzadev.minhabancada.pricing;

import io.github.lucasouzadev.minhabancada.collection.CardFinish;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/**
 * Lê o campo {@code pricing} da TCGdex.
 *
 * <p>Regras (documentadas no README):
 * <ul>
 *   <li>Cardmarket (EUR): {@code trend}, ou {@code avg} se faltar, vale para NORMAL e HOLO;
 *       {@code trend-holo}/{@code avg-holo} (a versão "foil" do Cardmarket) vale para REVERSE_HOLO.</li>
 *   <li>TCGplayer (USD): {@code marketPrice}, ou {@code midPrice}, da variante
 *       {@code normal}, {@code holofoil}/{@code holo} ou {@code reverse-holofoil}/{@code reverse}.</li>
 * </ul>
 * Fonte ou variante ausente simplesmente não gera preço: a TCGdex omite o que não tem.
 */
@Component
public class TcgdexPricingParser {

    public List<PriceQuote> parse(JsonNode pricing) {
        List<PriceQuote> quotes = new ArrayList<>();
        if (pricing == null || !pricing.isObject()) return quotes;

        JsonNode cm = pricing.path("cardmarket");
        if (cm.isObject()) {
            String currency = currency(cm, "EUR");
            BigDecimal normal = first(cm, "trend", "avg");
            BigDecimal foil = first(cm, "trend-holo", "avg-holo");
            add(quotes, PriceSource.CARDMARKET, CardFinish.NORMAL, currency, normal);
            add(quotes, PriceSource.CARDMARKET, CardFinish.HOLO, currency, normal);
            add(quotes, PriceSource.CARDMARKET, CardFinish.REVERSE_HOLO, currency, foil);
        }

        JsonNode tp = pricing.path("tcgplayer");
        if (tp.isObject()) {
            String currency = currency(tp, "USD");
            add(quotes, PriceSource.TCGPLAYER, CardFinish.NORMAL, currency, variant(tp, "normal"));
            add(quotes, PriceSource.TCGPLAYER, CardFinish.HOLO, currency, variant(tp, "holofoil", "holo"));
            add(quotes, PriceSource.TCGPLAYER, CardFinish.REVERSE_HOLO, currency,
                    variant(tp, "reverse-holofoil", "reverse"));
        }
        return quotes;
    }

    private static BigDecimal variant(JsonNode provider, String... keys) {
        for (String key : keys) {
            JsonNode v = provider.path(key);
            if (v.isObject()) {
                BigDecimal price = first(v, "marketPrice", "midPrice");
                if (price != null) return price;
            }
        }
        return null;
    }

    private static BigDecimal first(JsonNode node, String... fields) {
        for (String f : fields) {
            JsonNode v = node.path(f);
            if (v.isNumber() && v.asDouble() > 0) {
                return v.decimalValue().setScale(2, RoundingMode.HALF_UP);
            }
        }
        return null;
    }

    private static String currency(JsonNode provider, String fallback) {
        JsonNode unit = provider.path("unit");
        return unit.isString() && unit.asString().matches("[A-Z]{3}") ? unit.asString() : fallback;
    }

    private static void add(List<PriceQuote> out, PriceSource source, CardFinish finish,
                            String currency, BigDecimal amount) {
        if (amount != null) out.add(new PriceQuote(source, finish, currency, amount));
    }
}
