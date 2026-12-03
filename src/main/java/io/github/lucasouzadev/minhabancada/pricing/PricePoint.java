package io.github.lucasouzadev.minhabancada.pricing;

import io.github.lucasouzadev.minhabancada.collection.CardFinish;
import java.math.BigDecimal;
import java.time.LocalDate;

public record PricePoint(LocalDate date, PriceSource source, CardFinish finish, String currency, BigDecimal amount) {

    public static PricePoint from(PriceSnapshot s) {
        return new PricePoint(s.getCapturedOn(), s.getSource(), s.getFinish(), s.getCurrency(), s.getAmount());
    }
}
