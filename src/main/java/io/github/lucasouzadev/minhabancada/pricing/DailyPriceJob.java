package io.github.lucasouzadev.minhabancada.pricing;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Rotina diária. Horário em app.prices.cron (padrão: 6h de Brasília). */
@Component
public class DailyPriceJob {

    private final PriceUpdateService service;

    public DailyPriceJob(PriceUpdateService service) {
        this.service = service;
    }

    @Scheduled(cron = "${app.prices.cron}", zone = "${app.prices.zone}")
    public void run() {
        service.updateAll();
    }
}
