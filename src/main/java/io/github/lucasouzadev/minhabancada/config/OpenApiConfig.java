package io.github.lucasouzadev.minhabancada.config;

import io.github.lucasouzadev.minhabancada.security.AdminKeyFilter;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.util.stream.Stream;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Documentação: mostra no /docs o botão "Authorize" e marca as rotas que pedem a chave de admin. */
@Configuration
public class OpenApiConfig {

    private static final String SCHEME = "adminKey";

    @Bean
    OpenAPI api() {
        return new OpenAPI()
                .info(new Info().title("minha-bancada-api")
                        .description("Coleção de cartas Pokémon com caixas de deck e histórico de preços. "
                                + "Leitura pública: caixas publicadas, cartas soltas e itens de caixas publicadas, sem notas privadas. "
                                + "Para ler rascunhos/notas ou gravar, mande a chave de admin no cabeçalho "
                                + AdminKeyFilter.HEADER + ". Sem chave configurada, gravações estão desligadas.")
                        .version("0.1.0"))
                .components(new Components().addSecuritySchemes(SCHEME, new SecurityScheme()
                        .type(SecurityScheme.Type.APIKEY)
                        .in(SecurityScheme.In.HEADER)
                        .name(AdminKeyFilter.HEADER)));
    }

    @Bean
    OpenApiCustomizer writesNeedAdminKey() {
        return openApi -> openApi.getPaths().values().forEach(item -> {
            Stream.of(item.getPost(), item.getPut(), item.getPatch(), item.getDelete())
                        .filter(op -> op != null)
                        .forEach(op -> op.addSecurityItem(new SecurityRequirement().addList(SCHEME)));
            // OR alternatives: a key selects the administrative representation;
            // the empty requirement keeps anonymous public reads available.
            Stream.of(item.getGet(), item.getHead()).filter(op -> op != null)
                    .forEach(op -> op.addSecurityItem(new SecurityRequirement().addList(SCHEME))
                            .addSecurityItem(new SecurityRequirement()));
        });
    }
}
