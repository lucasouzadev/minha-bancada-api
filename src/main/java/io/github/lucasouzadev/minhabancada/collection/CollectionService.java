package io.github.lucasouzadev.minhabancada.collection;

import io.github.lucasouzadev.minhabancada.catalog.CatalogCard;
import io.github.lucasouzadev.minhabancada.catalog.CatalogService;
import io.github.lucasouzadev.minhabancada.deckbox.DeckBox;
import io.github.lucasouzadev.minhabancada.deckbox.DeckBoxRepository;
import io.github.lucasouzadev.minhabancada.web.NotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Regras da coleção. Devolve DTOs montados dentro da transação, porque o
 * open-in-view está desligado e as associações são preguiçosas.
 */
@Service
public class CollectionService {

    private final CollectionItemRepository items;
    private final DeckBoxRepository boxes;
    private final CatalogService catalog;
    private final Clock clock;

    public CollectionService(CollectionItemRepository items, DeckBoxRepository boxes,
                             CatalogService catalog, Clock clock) {
        this.items = items;
        this.boxes = boxes;
        this.catalog = catalog;
        this.clock = clock;
    }

    /** Filtro: todas, só as de uma caixa, ou só as soltas ({@code looseOnly}). */
    @Transactional(readOnly = true)
    public List<CollectionItemResponse> list(UUID deckBoxId, boolean looseOnly) {
        return find(deckBoxId, looseOnly).stream().map(CollectionItemResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<CollectionItem> find(UUID deckBoxId, boolean looseOnly) {
        if (looseOnly) return items.findByDeckBoxIsNullOrderByCreatedAtDesc();
        if (deckBoxId != null) return items.findByDeckBoxIdOrderByCreatedAtDesc(deckBoxId);
        return items.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public CollectionItemResponse get(UUID id) {
        return CollectionItemResponse.from(load(id));
    }

    /** Loose cards and cards in published boxes form the public showcase. */
    @Transactional(readOnly = true)
    public List<CollectionItem> findPublic(UUID deckBoxId, boolean looseOnly) {
        return find(deckBoxId, looseOnly).stream().filter(CollectionService::isPublic).toList();
    }

    @Transactional(readOnly = true)
    public List<CollectionItemResponse> listPublic(UUID deckBoxId, boolean looseOnly) {
        return findPublic(deckBoxId, looseOnly).stream().map(CollectionItemResponse::publicFrom).toList();
    }

    @Transactional(readOnly = true)
    public CollectionItemResponse getPublic(UUID id) {
        CollectionItem item = load(id);
        if (!isPublic(item)) throw new NotFoundException("Item não encontrado");
        return CollectionItemResponse.publicFrom(item);
    }

    private static boolean isPublic(CollectionItem item) {
        return item.getDeckBox() == null || item.getDeckBox().isPublished();
    }

    @Transactional
    public CollectionItemResponse add(CollectionItemRequest req) {
        CatalogCard card = catalog.getOrFetch(req.cardId());
        Instant now = Instant.now(clock);
        var item = new CollectionItem(card, req.quantity(), req.condition(), req.language(),
                req.finish(), req.notes(), now);
        if (req.deckBoxId() != null) item.storeIn(box(req.deckBoxId()), now);
        return CollectionItemResponse.from(items.save(item));
    }

    @Transactional
    public CollectionItemResponse update(UUID id, CollectionItemRequest req) {
        CollectionItem item = load(id);
        if (!item.getCard().getId().equals(req.cardId())) {
            throw new IllegalArgumentException("Para trocar a carta, apague o item e crie outro");
        }
        Instant now = Instant.now(clock);
        item.change(req.quantity(), req.condition(), req.language(), req.finish(), req.notes(), now);
        item.storeIn(req.deckBoxId() == null ? null : box(req.deckBoxId()), now);
        return CollectionItemResponse.from(item);
    }

    @Transactional
    public void remove(UUID id) {
        items.delete(load(id));
    }

    @Transactional
    public CollectionItemResponse storeIn(UUID itemId, UUID deckBoxId) {
        CollectionItem item = load(itemId);
        item.storeIn(box(deckBoxId), Instant.now(clock));
        return CollectionItemResponse.from(item);
    }

    /** Tira o item da caixa indicada; se ele não estiver nela, responde 404. */
    @Transactional
    public CollectionItemResponse takeOut(UUID itemId, UUID deckBoxId) {
        CollectionItem item = load(itemId);
        if (item.getDeckBox() == null || !item.getDeckBox().getId().equals(deckBoxId)) {
            throw new NotFoundException("Esse item não está nessa caixa");
        }
        item.storeIn(null, Instant.now(clock));
        return CollectionItemResponse.from(item);
    }

    private CollectionItem load(UUID id) {
        return items.findWithCardById(id)
                .orElseThrow(() -> new NotFoundException("Item " + id + " não está na coleção"));
    }

    private DeckBox box(UUID id) {
        return boxes.findById(id).orElseThrow(() -> new NotFoundException("Caixa " + id + " não existe"));
    }
}
