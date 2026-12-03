package io.github.lucasouzadev.minhabancada.collection;

import io.github.lucasouzadev.minhabancada.catalog.CardResponse;
import java.time.Instant;
import java.util.UUID;

public record CollectionItemResponse(
        UUID id,
        CardResponse card,
        int quantity,
        CardCondition condition,
        String language,
        CardFinish finish,
        String notes,
        UUID deckBoxId,
        Instant createdAt,
        Instant updatedAt) {

    public static CollectionItemResponse from(CollectionItem i) {
        return new CollectionItemResponse(i.getId(), CardResponse.from(i.getCard()), i.getQuantity(),
                i.getCondition(), i.getLanguage(), i.getFinish(), i.getNotes(),
                i.getDeckBox() == null ? null : i.getDeckBox().getId(), i.getCreatedAt(), i.getUpdatedAt());
    }
}
