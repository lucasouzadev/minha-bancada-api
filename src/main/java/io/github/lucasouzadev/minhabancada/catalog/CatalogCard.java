package io.github.lucasouzadev.minhabancada.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** Carta do catálogo da TCGdex guardada localmente, para não depender da API a cada leitura. */
@Entity
@Table(name = "catalog_card")
public class CatalogCard {

    @Id
    private String id;

    @Column(name = "local_id", nullable = false)
    private String localId;

    @Column(nullable = false)
    private String name;

    @Column(name = "set_id")
    private String setId;

    @Column(name = "set_name")
    private String setName;

    private String rarity;

    @Column(name = "image_url")
    private String imageUrl;

    @Column(name = "fetched_at", nullable = false)
    private Instant fetchedAt;

    protected CatalogCard() {
    }

    public CatalogCard(String id, String localId, String name, String setId, String setName,
                       String rarity, String imageUrl, Instant fetchedAt) {
        this.id = id;
        this.localId = localId;
        this.name = name;
        this.setId = setId;
        this.setName = setName;
        this.rarity = rarity;
        this.imageUrl = imageUrl;
        this.fetchedAt = fetchedAt;
    }

    public String getId() { return id; }
    public String getLocalId() { return localId; }
    public String getName() { return name; }
    public String getSetId() { return setId; }
    public String getSetName() { return setName; }
    public String getRarity() { return rarity; }
    public String getImageUrl() { return imageUrl; }
    public Instant getFetchedAt() { return fetchedAt; }
}
