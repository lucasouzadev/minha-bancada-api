package io.github.lucasouzadev.minhabancada.collection;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/**
 * Entrada para criar ou alterar um lote. {@code cardId} é o id da TCGdex (ex.: swsh3-136);
 * {@code language} é o idioma impresso na carta (pt, en, ja...).
 */
public record CollectionItemRequest(
        @NotBlank @Size(max = 64) @Pattern(regexp = "[A-Za-z0-9.\\-]+", message = "id de carta inválido")
        String cardId,
        @NotNull @Min(1) @Max(9999) Integer quantity,
        @NotNull CardCondition condition,
        @NotBlank @Pattern(regexp = "[a-z]{2}(-[a-z]{2})?", message = "use um código de idioma como pt ou en")
        String language,
        @NotNull CardFinish finish,
        @Size(max = 500) String notes,
        UUID deckBoxId) {
}
