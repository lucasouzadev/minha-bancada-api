package io.github.lucasouzadev.minhabancada.catalog;

import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/catalog")
@Validated
public class CatalogController {

    private final CatalogService catalog;

    public CatalogController(CatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/search")
    public List<CardSummary> search(@RequestParam @Size(min = 2, max = 80) String name) {
        return catalog.search(name);
    }

    @GetMapping("/{cardId}")
    public CardResponse get(@PathVariable String cardId) {
        return CardResponse.from(catalog.getOrFetch(cardId));
    }
}
