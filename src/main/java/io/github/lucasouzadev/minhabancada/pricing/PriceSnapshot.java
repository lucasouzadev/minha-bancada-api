package io.github.lucasouzadev.minhabancada.pricing;

import io.github.lucasouzadev.minhabancada.catalog.CatalogCard;
import io.github.lucasouzadev.minhabancada.collection.CardFinish;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Preço de uma carta num dia. Um por carta, fonte e acabamento: rodar de novo no mesmo dia atualiza. */
@Entity
@Table(name = "price_snapshot")
public class PriceSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "card_id")
    private CatalogCard card;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PriceSource source;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CardFinish finish;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(name = "captured_on", nullable = false)
    private LocalDate capturedOn;

    protected PriceSnapshot() {
    }

    public PriceSnapshot(CatalogCard card, PriceQuote quote, LocalDate capturedOn) {
        this.card = card;
        this.source = quote.source();
        this.finish = quote.finish();
        this.currency = quote.currency();
        this.amount = quote.amount();
        this.capturedOn = capturedOn;
    }

    public void update(PriceQuote quote) {
        this.currency = quote.currency();
        this.amount = quote.amount();
    }

    public Long getId() { return id; }
    public CatalogCard getCard() { return card; }
    public PriceSource getSource() { return source; }
    public CardFinish getFinish() { return finish; }
    public String getCurrency() { return currency; }
    public BigDecimal getAmount() { return amount; }
    public LocalDate getCapturedOn() { return capturedOn; }
}
