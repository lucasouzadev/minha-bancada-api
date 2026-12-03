package io.github.lucasouzadev.minhabancada.collection;

import io.github.lucasouzadev.minhabancada.catalog.CatalogCard;
import io.github.lucasouzadev.minhabancada.deckbox.DeckBox;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * Um lote de cópias iguais na coleção: mesma carta, estado, idioma e acabamento.
 * Pode estar guardado numa caixa de deck ou solto.
 */
@Entity
@Table(name = "collection_item")
public class CollectionItem {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "card_id")
    private CatalogCard card;

    @Column(nullable = false)
    private int quantity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CardCondition condition;

    @Column(nullable = false, length = 8)
    private String language;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CardFinish finish;

    private String notes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "deck_box_id")
    private DeckBox deckBox;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected CollectionItem() {
    }

    public CollectionItem(CatalogCard card, int quantity, CardCondition condition, String language,
                          CardFinish finish, String notes, Instant now) {
        this.id = UUID.randomUUID();
        this.card = card;
        this.createdAt = now;
        change(quantity, condition, language, finish, notes, now);
    }

    public void change(int quantity, CardCondition condition, String language, CardFinish finish,
                       String notes, Instant now) {
        this.quantity = quantity;
        this.condition = condition;
        this.language = language;
        this.finish = finish;
        this.notes = notes;
        this.updatedAt = now;
    }

    public void storeIn(DeckBox box, Instant now) {
        this.deckBox = box;
        this.updatedAt = now;
    }

    public UUID getId() { return id; }
    public CatalogCard getCard() { return card; }
    public int getQuantity() { return quantity; }
    public CardCondition getCondition() { return condition; }
    public String getLanguage() { return language; }
    public CardFinish getFinish() { return finish; }
    public String getNotes() { return notes; }
    public DeckBox getDeckBox() { return deckBox; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
