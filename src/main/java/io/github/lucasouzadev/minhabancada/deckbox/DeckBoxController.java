package io.github.lucasouzadev.minhabancada.deckbox;

import io.github.lucasouzadev.minhabancada.collection.CollectionItemResponse;
import io.github.lucasouzadev.minhabancada.collection.CollectionService;
import io.github.lucasouzadev.minhabancada.valuation.CollectionValue;
import io.github.lucasouzadev.minhabancada.valuation.ValuationService;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import io.github.lucasouzadev.minhabancada.security.AdminKeyFilter;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/deck-boxes")
public class DeckBoxController {

    private final DeckBoxService boxes;
    private final CollectionService collection;
    private final ValuationService valuation;

    public DeckBoxController(DeckBoxService boxes, CollectionService collection, ValuationService valuation) {
        this.boxes = boxes;
        this.collection = collection;
        this.valuation = valuation;
    }

    @GetMapping
    public List<DeckBoxResponse> list(@RequestParam(defaultValue = "false") boolean published, HttpServletRequest request) {
        return boxes.list(published || !AdminKeyFilter.isAdmin(request)).stream().map(DeckBoxResponse::from).toList();
    }

    @GetMapping("/{slug}")
    public DeckBoxResponse get(@PathVariable String slug, HttpServletRequest request) {
        return DeckBoxResponse.from(boxes.getVisible(slug, AdminKeyFilter.isAdmin(request)));
    }

    @PostMapping
    public ResponseEntity<DeckBoxResponse> create(@Valid @RequestBody DeckBoxRequest req) {
        var box = boxes.create(req);
        var location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{slug}").buildAndExpand(box.getSlug()).toUri();
        return ResponseEntity.created(location).body(DeckBoxResponse.from(box));
    }

    @PutMapping("/{slug}")
    public DeckBoxResponse update(@PathVariable String slug, @Valid @RequestBody DeckBoxRequest req) {
        return DeckBoxResponse.from(boxes.update(slug, req));
    }

    @DeleteMapping("/{slug}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String slug) {
        boxes.delete(slug);
    }

    /** As cartas guardadas nesta caixa. */
    @GetMapping("/{slug}/cards")
    public List<CollectionItemResponse> cards(@PathVariable String slug, HttpServletRequest request) {
        boolean admin = AdminKeyFilter.isAdmin(request);
        UUID boxId = boxes.getVisible(slug, admin).getId();
        return admin ? collection.list(boxId, false) : collection.listPublic(boxId, false);
    }

    /** Guarda um item da coleção nesta caixa (tira de onde estava). */
    @PutMapping("/{slug}/cards/{itemId}")
    public CollectionItemResponse store(@PathVariable String slug, @PathVariable UUID itemId) {
        return collection.storeIn(itemId, boxes.get(slug).getId());
    }

    /** Tira o item da caixa; ele continua na coleção, solto. */
    @DeleteMapping("/{slug}/cards/{itemId}")
    public CollectionItemResponse takeOut(@PathVariable String slug, @PathVariable UUID itemId) {
        return collection.takeOut(itemId, boxes.get(slug).getId());
    }

    @GetMapping("/{slug}/value")
    public CollectionValue value(@PathVariable String slug, HttpServletRequest request) {
        boolean admin = AdminKeyFilter.isAdmin(request);
        UUID boxId = boxes.getVisible(slug, admin).getId();
        return admin ? valuation.valueOf(boxId) : valuation.publicValueOf(boxId);
    }
}
