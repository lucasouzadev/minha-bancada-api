package io.github.lucasouzadev.minhabancada.catalog;

import io.github.lucasouzadev.minhabancada.pricing.PriceQuote;
import java.util.List;

/** O que a TCGdex devolve de uma carta, já convertido para o nosso formato. */
public record TcgdexCard(
        String id,
        String localId,
        String name,
        String setId,
        String setName,
        String rarity,
        String imageUrl,
        List<PriceQuote> prices) {
}
