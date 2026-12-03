package io.github.lucasouzadev.minhabancada.support;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import java.io.IOException;
import java.io.UncheckedIOException;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * Base dos testes de integração: sobe um PostgreSQL de verdade, embutido (sem Docker),
 * uma vez para toda a suíte. O Flyway roda as mesmas migrations de produção.
 */
@SpringBootTest(properties = {
        "app.prices.cron=-",
        "app.admin-key=" + PostgresIntegrationTest.ADMIN_KEY,
        "app.tcgdex.base-url=http://localhost:9/v2"
})
public abstract class PostgresIntegrationTest {

    /** Chave de admin dos testes: as rotas que gravam pedem o cabeçalho X-Admin-Key com ela. */
    public static final String ADMIN_KEY = "chave-de-teste";

    private static final EmbeddedPostgres POSTGRES = start();

    private static EmbeddedPostgres start() {
        try {
            return EmbeddedPostgres.start();
        } catch (IOException e) {
            throw new UncheckedIOException("Não consegui subir o PostgreSQL embutido", e);
        }
    }

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> POSTGRES.getJdbcUrl("postgres", "postgres"));
        registry.add("spring.datasource.username", () -> "postgres");
        registry.add("spring.datasource.password", () -> "postgres");
    }
}
