package io.github.lucasouzadev.minhabancada.valuation;

import io.github.lucasouzadev.minhabancada.collection.CardFinish;
import io.github.lucasouzadev.minhabancada.collection.CollectionItem;
import io.github.lucasouzadev.minhabancada.collection.CollectionService;
import io.github.lucasouzadev.minhabancada.pricing.PriceSnapshot;
import io.github.lucasouzadev.minhabancada.pricing.PriceSnapshotRepository;
import io.github.lucasouzadev.minhabancada.pricing.PriceSource;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Soma o valor das cartas usando o último preço guardado de cada uma. */
@Service
public class ValuationService {

    private final CollectionService collection;
    private final PriceSnapshotRepository snapshots;

    public ValuationService(CollectionService collection, PriceSnapshotRepository snapshots) {
        this.collection = collection;
        this.snapshots = snapshots;
    }

    /** {@code deckBoxId} nulo = coleção inteira. */
    @Transactional(readOnly = true)
    public CollectionValue valueOf(UUID deckBoxId) {
        return valueOfItems(collection.find(deckBoxId, false));
    }

    @Transactional(readOnly = true)
    public CollectionValue publicValueOf(UUID deckBoxId) {
        return valueOfItems(collection.findPublic(deckBoxId, false));
    }

    private CollectionValue valueOfItems(List<CollectionItem> items) {
        Set<String> cardIds = items.stream().map(i -> i.getCard().getId()).collect(Collectors.toSet());
        List<PriceSnapshot> latest = cardIds.isEmpty() ? List.of() : snapshots.latestFor(cardIds);
        return compute(items, latest);
    }

    /** Cálculo puro, separado para ser testado sem banco. */
    static CollectionValue compute(List<CollectionItem> items, List<PriceSnapshot> latest) {
        Map<Key, PriceSnapshot> price = new HashMap<>();
        for (PriceSnapshot s : latest) price.put(new Key(s.getCard().getId(), s.getSource(), s.getFinish()), s);

        int copies = items.stream().mapToInt(CollectionItem::getQuantity).sum();
        List<CollectionValue.Total> totals = new ArrayList<>();
        for (PriceSource source : PriceSource.values()) {
            BigDecimal amount = BigDecimal.ZERO;
            String currency = null;
            LocalDate oldest = null;
            int priced = 0;
            for (CollectionItem item : items) {
                PriceSnapshot s = price.get(new Key(item.getCard().getId(), source, item.getFinish()));
                if (s == null) continue;
                amount = amount.add(s.getAmount().multiply(BigDecimal.valueOf(item.getQuantity())));
                currency = s.getCurrency();
                oldest = oldest == null || s.getCapturedOn().isBefore(oldest) ? s.getCapturedOn() : oldest;
                priced += item.getQuantity();
            }
            if (currency != null) {
                totals.add(new CollectionValue.Total(source, currency, amount, priced, copies - priced, oldest));
            }
        }
        return new CollectionValue(copies, totals);
    }

    private record Key(String cardId, PriceSource source, CardFinish finish) {
    }
}
