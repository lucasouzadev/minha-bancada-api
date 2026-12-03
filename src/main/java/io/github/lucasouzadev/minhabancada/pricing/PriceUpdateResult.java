package io.github.lucasouzadev.minhabancada.pricing;

import java.time.LocalDate;

public record PriceUpdateResult(LocalDate date, int cards, int updated, int withoutPrice, int failed) {
}
