package io.github.lucasouzadev.minhabancada.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class WebConfigTest {

    @Test
    void semVariavelFicamSoOsEnderecosDoFront() {
        assertThat(new WebConfig("").origins()).containsExactlyElementsOf(WebConfig.DEFAULT_ORIGINS);
    }

    @Test
    void variavelAcrescentaEnderecosSemRepetirETiraBarraDoFim() {
        assertThat(new WebConfig(" https://minha-bancada.dev/ , http://localhost:5173,,").origins())
                .startsWith(WebConfig.DEFAULT_ORIGINS.toArray(String[]::new))
                .endsWith("https://minha-bancada.dev")
                .hasSize(WebConfig.DEFAULT_ORIGINS.size() + 1);
    }
}
