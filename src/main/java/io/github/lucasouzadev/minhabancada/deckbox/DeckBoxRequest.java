package io.github.lucasouzadev.minhabancada.deckbox;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Set;

/** Limites iguais aos do normalizeDrop do minha_bancada. */
public record DeckBoxRequest(
        @NotBlank @Size(max = 120) @Pattern(regexp = "[a-z0-9-]+", message = "use letras minúsculas, números e hífen")
        String slug,
        @NotBlank @Size(max = 120) String name,
        @Size(max = 160) String subtitle,
        @Size(max = 4000) String description,
        @NotNull @Min(10) @Max(2000) Integer widthMm,
        @NotNull @Min(10) @Max(2000) Integer heightMm,
        @NotNull @Min(5) @Max(2000) Integer depthMm,
        BoxFinish finish,
        OpenMode openMode,
        @Pattern(regexp = "#([0-9a-fA-F]{3}){1,2}", message = "cor em #rgb ou #rrggbb") String innerColor,
        @Pattern(regexp = "#([0-9a-fA-F]{3}){1,2}", message = "cor em #rgb ou #rrggbb") String tissueColor,
        @Size(max = 30) Set<@NotBlank @Size(max = 40) String> tags,
        Boolean published) {
}
