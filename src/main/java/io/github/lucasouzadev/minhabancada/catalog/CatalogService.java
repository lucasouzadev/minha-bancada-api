package io.github.lucasouzadev.minhabancada.catalog;

import io.github.lucasouzadev.minhabancada.web.NotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CatalogService {

    private final CatalogCardRepository repository;
    private final TcgdexClient tcgdex;
    private final Clock clock;

    public CatalogService(CatalogCardRepository repository, TcgdexClient tcgdex, Clock clock) {
        this.repository = repository;
        this.tcgdex = tcgdex;
        this.clock = clock;
    }

    /** Devolve a carta do banco; se ainda não existe, busca na TCGdex e guarda. */
    @Transactional
    public CatalogCard getOrFetch(String cardId) {
        return repository.findById(cardId).orElseGet(() -> {
            TcgdexCard remote = tcgdex.fetchCard(cardId)
                    .orElseThrow(() -> new NotFoundException("A carta " + cardId + " não existe na TCGdex"));
            return repository.save(toEntity(remote));
        });
    }

    public List<CardSummary> search(String name) {
        return tcgdex.search(name);
    }

    private CatalogCard toEntity(TcgdexCard c) {
        return new CatalogCard(c.id(), c.localId(), c.name(), c.setId(), c.setName(),
                c.rarity(), c.imageUrl(), Instant.now(clock));
    }
}
