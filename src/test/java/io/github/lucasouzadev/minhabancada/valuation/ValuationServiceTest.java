package io.github.lucasouzadev.minhabancada.valuation;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.lucasouzadev.minhabancada.catalog.CatalogCard;
import io.github.lucasouzadev.minhabancada.collection.CardCondition;
import io.github.lucasouzadev.minhabancada.collection.CardFinish;
import io.github.lucasouzadev.minhabancada.collection.CollectionItem;
import io.github.lucasouzadev.minhabancada.pricing.PriceQuote;
import io.github.lucasouzadev.minhabancada.pricing.PriceSnapshot;
import io.github.lucasouzadev.minhabancada.pricing.PriceSource;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class ValuationServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-03T10:00:00Z");
    private final CatalogCard charizard = card("sv3pt5-6");
    private final CatalogCard pikachu = card("swsh3-136");

    @Test
    void multiplicaPelaQuantidadeEUsaOAcabamentoCerto() {
        var items = List.of(
                item(charizard, 2, CardFinish.HOLO),
                item(pikachu, 3, CardFinish.REVERSE_HOLO));
        var prices = List.of(
                snap(charizard, PriceSource.CARDMARKET, CardFinish.HOLO, "EUR", "10.00", "2026-12-03"),
                snap(charizard, PriceSource.CARDMARKET, CardFinish.NORMAL, "EUR", "99.00", "2026-12-03"),
                snap(pikachu, PriceSource.CARDMARKET, CardFinish.REVERSE_HOLO, "EUR", "0.50", "2026-12-02"));

        CollectionValue value = ValuationService.compute(items, prices);

        assertThat(value.copies()).isEqualTo(5);
        assertThat(value.totals()).singleElement().satisfies(t -> {
            assertThat(t.source()).isEqualTo(PriceSource.CARDMARKET);
            assertThat(t.currency()).isEqualTo("EUR");
            assertThat(t.amount()).isEqualByComparingTo("21.50");
            assertThat(t.pricedCopies()).isEqualTo(5);
            assertThat(t.unpricedCopies()).isZero();
            assertThat(t.pricedOn()).isEqualTo(LocalDate.parse("2026-12-02"));
        });
    }

    @Test
    void contaCopiasSemPrecoEmCadaFonte() {
        var items = List.of(item(charizard, 1, CardFinish.HOLO), item(pikachu, 4, CardFinish.NORMAL));
        var prices = List.of(snap(charizard, PriceSource.TCGPLAYER, CardFinish.HOLO, "USD", "12.00", "2026-12-03"));

        CollectionValue value = ValuationService.compute(items, prices);

        assertThat(value.totals()).singleElement().satisfies(t -> {
            assertThat(t.source()).isEqualTo(PriceSource.TCGPLAYER);
            assertThat(t.amount()).isEqualByComparingTo("12.00");
            assertThat(t.pricedCopies()).isEqualTo(1);
            assertThat(t.unpricedCopies()).isEqualTo(4);
        });
    }

    @Test
    void colecaoVaziaNaoTemTotais() {
        assertThat(ValuationService.compute(List.of(), List.of()))
                .isEqualTo(new CollectionValue(0, List.of()));
    }

    private static CatalogCard card(String id) {
        return new CatalogCard(id, "1", id, "set", "Set", "Rare", null, NOW);
    }

    private static CollectionItem item(CatalogCard card, int qty, CardFinish finish) {
        return new CollectionItem(card, qty, CardCondition.NEAR_MINT, "pt", finish, null, NOW);
    }

    private static PriceSnapshot snap(CatalogCard card, PriceSource source, CardFinish finish,
                                      String currency, String amount, String day) {
        return new PriceSnapshot(card, new PriceQuote(source, finish, currency, new BigDecimal(amount)),
                LocalDate.parse(day));
    }
}
