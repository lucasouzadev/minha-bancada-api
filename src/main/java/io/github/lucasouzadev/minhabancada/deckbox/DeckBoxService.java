package io.github.lucasouzadev.minhabancada.deckbox;

import io.github.lucasouzadev.minhabancada.web.ConflictException;
import io.github.lucasouzadev.minhabancada.web.NotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DeckBoxService {

    private final DeckBoxRepository boxes;
    private final Clock clock;

    public DeckBoxService(DeckBoxRepository boxes, Clock clock) {
        this.boxes = boxes;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<DeckBox> list(boolean publishedOnly) {
        return publishedOnly ? boxes.findByPublishedTrueOrderByCreatedAtDesc() : boxes.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public DeckBox get(String slug) {
        return boxes.findBySlug(slug).orElseThrow(() -> new NotFoundException("Caixa " + slug + " não existe"));
    }

    @Transactional(readOnly = true)
    public DeckBox getVisible(String slug, boolean admin) {
        DeckBox box = get(slug);
        if (!admin && !box.isPublished()) throw new NotFoundException("Caixa não encontrada");
        return box;
    }

    @Transactional
    public DeckBox create(DeckBoxRequest req) {
        if (boxes.existsBySlug(req.slug())) throw new ConflictException("Já existe uma caixa com o slug " + req.slug());
        Instant now = Instant.now(clock);
        var box = new DeckBox(req.slug(), now);
        box.apply(req, now);
        return boxes.save(box);
    }

    @Transactional
    public DeckBox update(String slug, DeckBoxRequest req) {
        DeckBox box = get(slug);
        if (!slug.equals(req.slug()) && boxes.existsBySlug(req.slug())) {
            throw new ConflictException("Já existe uma caixa com o slug " + req.slug());
        }
        box.apply(req, Instant.now(clock));
        return box;
    }

    /** Apagar a caixa não apaga as cartas: elas voltam a ficar soltas na coleção. */
    @Transactional
    public void delete(String slug) {
        boxes.delete(get(slug));
    }
}
