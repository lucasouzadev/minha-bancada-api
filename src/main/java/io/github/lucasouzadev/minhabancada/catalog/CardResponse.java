package io.github.lucasouzadev.minhabancada.catalog;

public record CardResponse(String id, String localId, String name, String setId, String setName,
                           String rarity, String imageUrl) {

    public static CardResponse from(CatalogCard c) {
        return new CardResponse(c.getId(), c.getLocalId(), c.getName(), c.getSetId(), c.getSetName(),
                c.getRarity(), c.getImageUrl());
    }
}
