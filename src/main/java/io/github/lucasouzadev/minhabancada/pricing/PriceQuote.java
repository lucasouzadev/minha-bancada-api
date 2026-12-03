package io.github.lucasouzadev.minhabancada.pricing;

import io.github.lucasouzadev.minhabancada.collection.CardFinish;
import java.math.BigDecimal;

/** Um preço lido da fonte, antes de virar histórico. */
public record PriceQuote(PriceSource source, CardFinish finish, String currency, BigDecimal amount) {
}
