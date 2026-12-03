package io.github.lucasouzadev.minhabancada.valuation;

import io.github.lucasouzadev.minhabancada.pricing.PriceSource;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Valor de um conjunto de cartas (a coleção toda ou uma caixa).
 * Cada fonte tem a sua moeda, então os totais não são somados entre si.
 *
 * @param copies         total de cópias somando as quantidades
 * @param totals         um total por fonte, na moeda dela
 */
public record CollectionValue(int copies, List<Total> totals) {

    /**
     * @param pricedCopies   cópias que tinham preço nessa fonte
     * @param unpricedCopies cópias sem preço nessa fonte (entram como zero)
     * @param pricedOn       data do preço mais antigo usado no total
     */
    public record Total(PriceSource source, String currency, BigDecimal amount,
                        int pricedCopies, int unpricedCopies, LocalDate pricedOn) {
    }
}
