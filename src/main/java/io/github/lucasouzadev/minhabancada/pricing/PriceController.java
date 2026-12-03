package io.github.lucasouzadev.minhabancada.pricing;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class PriceController {

    private final PriceSnapshotRepository snapshots;
    private final PriceUpdateService updater;
    private final Clock clock;

    public PriceController(PriceSnapshotRepository snapshots, PriceUpdateService updater, Clock clock) {
        this.snapshots = snapshots;
        this.updater = updater;
        this.clock = clock;
    }

    /** Histórico de uma carta. Sem datas, devolve os últimos 90 dias. */
    @GetMapping("/cards/{cardId}/prices")
    public List<PricePoint> history(
            @PathVariable String cardId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        LocalDate end = to != null ? to : LocalDate.now(clock);
        LocalDate start = from != null ? from : end.minusDays(90);
        return snapshots.history(cardId, start, end).stream().map(PricePoint::from).toList();
    }

    /** Roda a busca de preços agora, sem esperar a rotina diária. */
    @PostMapping("/prices/refresh")
    public PriceUpdateResult refresh() {
        return updater.updateAll();
    }
}
