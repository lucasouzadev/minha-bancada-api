package io.github.lucasouzadev.minhabancada.pricing;

import io.github.lucasouzadev.minhabancada.catalog.CatalogCard;
import io.github.lucasouzadev.minhabancada.catalog.CatalogCardRepository;
import io.github.lucasouzadev.minhabancada.catalog.TcgdexCard;
import io.github.lucasouzadev.minhabancada.catalog.TcgdexClient;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Busca o preço de hoje de cada carta da coleção e grava no histórico.
 * Cada carta é gravada na sua própria transação: se a TCGdex falhar numa, as outras seguem.
 */
@Service
public class PriceUpdateService {

    private static final Logger log = LoggerFactory.getLogger(PriceUpdateService.class);

    private final CatalogCardRepository cards;
    private final PriceSnapshotRepository snapshots;
    private final TcgdexClient tcgdex;
    private final TransactionTemplate tx;
    private final Clock clock;

    public PriceUpdateService(CatalogCardRepository cards, PriceSnapshotRepository snapshots,
                              TcgdexClient tcgdex, TransactionTemplate tx, Clock clock) {
        this.cards = cards;
        this.snapshots = snapshots;
        this.tcgdex = tcgdex;
        this.tx = tx;
        this.clock = clock;
    }

    public PriceUpdateResult updateAll() {
        LocalDate today = LocalDate.now(clock);
        List<CatalogCard> toUpdate = cards.findAllInCollection();
        int updated = 0, withoutPrice = 0, failed = 0;

        for (CatalogCard card : toUpdate) {
            try {
                List<PriceQuote> quotes = tcgdex.fetchCard(card.getId()).map(TcgdexCard::prices).orElse(List.of());
                if (quotes.isEmpty()) {
                    withoutPrice++;
                    continue;
                }
                tx.executeWithoutResult(status -> save(card, quotes, today));
                updated++;
            } catch (RuntimeException ex) {
                failed++;
                log.warn("Preço da carta {} não atualizado: {}", card.getId(), ex.getMessage());
            }
        }
        log.info("Preços de {}: {} cartas atualizadas, {} sem preço, {} com falha",
                today, updated, withoutPrice, failed);
        return new PriceUpdateResult(today, toUpdate.size(), updated, withoutPrice, failed);
    }

    private void save(CatalogCard card, List<PriceQuote> quotes, LocalDate day) {
        for (PriceQuote q : quotes) {
            snapshots.findByCardIdAndSourceAndFinishAndCapturedOn(card.getId(), q.source(), q.finish(), day)
                    .ifPresentOrElse(s -> s.update(q), () -> snapshots.save(new PriceSnapshot(card, q, day)));
        }
    }
}
