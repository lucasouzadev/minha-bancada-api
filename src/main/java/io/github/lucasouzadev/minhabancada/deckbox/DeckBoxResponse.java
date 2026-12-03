package io.github.lucasouzadev.minhabancada.deckbox;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record DeckBoxResponse(
        UUID id, String slug, String name, String subtitle, String description,
        int widthMm, int heightMm, int depthMm, BoxFinish finish, OpenMode openMode,
        String innerColor, String tissueColor, List<String> tags, boolean published,
        Instant createdAt, Instant updatedAt) {

    public static DeckBoxResponse from(DeckBox b) {
        return new DeckBoxResponse(b.getId(), b.getSlug(), b.getName(), b.getSubtitle(), b.getDescription(),
                b.getWidthMm(), b.getHeightMm(), b.getDepthMm(), b.getFinish(), b.getOpenMode(),
                b.getInnerColor(), b.getTissueColor(), List.copyOf(b.getTags()), b.isPublished(),
                b.getCreatedAt(), b.getUpdatedAt());
    }
}
