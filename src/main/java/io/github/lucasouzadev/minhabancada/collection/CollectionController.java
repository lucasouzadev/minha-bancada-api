package io.github.lucasouzadev.minhabancada.collection;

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
@RequestMapping("/api/collection")
public class CollectionController {

    private final CollectionService collection;
    private final ValuationService valuation;

    public CollectionController(CollectionService collection, ValuationService valuation) {
        this.collection = collection;
        this.valuation = valuation;
    }

    @GetMapping
    public List<CollectionItemResponse> list(@RequestParam(required = false) UUID deckBoxId,
                                             @RequestParam(defaultValue = "false") boolean loose,
                                             HttpServletRequest request) {
        return AdminKeyFilter.isAdmin(request) ? collection.list(deckBoxId, loose) : collection.listPublic(deckBoxId, loose);
    }

    @GetMapping("/{id}")
    public CollectionItemResponse get(@PathVariable UUID id, HttpServletRequest request) {
        return AdminKeyFilter.isAdmin(request) ? collection.get(id) : collection.getPublic(id);
    }

    @PostMapping
    public ResponseEntity<CollectionItemResponse> add(@Valid @RequestBody CollectionItemRequest req) {
        var item = collection.add(req);
        var location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(item.id()).toUri();
        return ResponseEntity.created(location).body(item);
    }

    @PutMapping("/{id}")
    public CollectionItemResponse update(@PathVariable UUID id, @Valid @RequestBody CollectionItemRequest req) {
        return collection.update(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable UUID id) {
        collection.remove(id);
    }

    /** Quanto a coleção inteira vale hoje, por moeda e fonte. */
    @GetMapping("/value")
    public CollectionValue value(HttpServletRequest request) {
        return AdminKeyFilter.isAdmin(request) ? valuation.valueOf(null) : valuation.publicValueOf(null);
    }
}
