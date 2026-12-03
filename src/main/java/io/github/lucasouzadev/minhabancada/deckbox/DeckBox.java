package io.github.lucasouzadev.minhabancada.deckbox;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Caixa de deck do mostruário 3D. Os campos vêm do tipo Drop do minha_bancada
 * (medidas em mm, acabamento, abertura, cores internas); a lista de itens do Drop
 * virou as cartas guardadas, que ficam em {@code collection_item.deck_box_id}.
 */
@Entity
@Table(name = "deck_box")
public class DeckBox {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true)
    private String slug;

    @Column(nullable = false)
    private String name;

    private String subtitle;

    private String description;

    @Column(name = "width_mm", nullable = false)
    private int widthMm;

    @Column(name = "height_mm", nullable = false)
    private int heightMm;

    @Column(name = "depth_mm", nullable = false)
    private int depthMm;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BoxFinish finish;

    @Enumerated(EnumType.STRING)
    @Column(name = "open_mode", nullable = false)
    private OpenMode openMode;

    @Column(name = "inner_color", nullable = false)
    private String innerColor;

    @Column(name = "tissue_color", nullable = false)
    private String tissueColor;

    @ElementCollection
    @CollectionTable(name = "deck_box_tag", joinColumns = @JoinColumn(name = "deck_box_id"))
    @Column(name = "tag")
    @OrderBy
    private Set<String> tags = new LinkedHashSet<>();

    @Column(nullable = false)
    private boolean published;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected DeckBox() {
    }

    public DeckBox(String slug, Instant now) {
        this.id = UUID.randomUUID();
        this.slug = slug;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void apply(DeckBoxRequest r, Instant now) {
        this.slug = r.slug();
        this.name = r.name();
        this.subtitle = r.subtitle();
        this.description = r.description();
        this.widthMm = r.widthMm();
        this.heightMm = r.heightMm();
        this.depthMm = r.depthMm();
        this.finish = r.finish() != null ? r.finish() : BoxFinish.MATTE;
        this.openMode = r.openMode() != null ? r.openMode() : OpenMode.TOP;
        this.innerColor = r.innerColor() != null ? r.innerColor() : "#111111";
        this.tissueColor = r.tissueColor() != null ? r.tissueColor() : "#f2f2f2";
        this.tags.clear();
        if (r.tags() != null) this.tags.addAll(r.tags());
        this.published = Boolean.TRUE.equals(r.published());
        this.updatedAt = now;
    }

    public UUID getId() { return id; }
    public String getSlug() { return slug; }
    public String getName() { return name; }
    public String getSubtitle() { return subtitle; }
    public String getDescription() { return description; }
    public int getWidthMm() { return widthMm; }
    public int getHeightMm() { return heightMm; }
    public int getDepthMm() { return depthMm; }
    public BoxFinish getFinish() { return finish; }
    public OpenMode getOpenMode() { return openMode; }
    public String getInnerColor() { return innerColor; }
    public String getTissueColor() { return tissueColor; }
    public Set<String> getTags() { return tags; }
    public boolean isPublished() { return published; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
