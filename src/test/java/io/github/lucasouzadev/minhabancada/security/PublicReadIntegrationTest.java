package io.github.lucasouzadev.minhabancada.security;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.lucasouzadev.minhabancada.support.PostgresIntegrationTest;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

/** Tests the HTTP boundary, including direct IDs, aggregates, notes and cache policy. */
@AutoConfigureMockMvc
class PublicReadIntegrationTest extends PostgresIntegrationTest {
    private static final UUID PUBLIC_BOX = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID DRAFT_BOX = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID PUBLIC_ITEM = UUID.fromString("00000000-0000-0000-0000-000000000011");
    private static final UUID DRAFT_ITEM = UUID.fromString("00000000-0000-0000-0000-000000000012");
    private static final UUID LOOSE_ITEM = UUID.fromString("00000000-0000-0000-0000-000000000013");

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void seed() {
        jdbc.execute("truncate price_snapshot, collection_item, deck_box_tag, deck_box, catalog_card cascade");
        jdbc.update("insert into catalog_card(id, local_id, name, fetched_at) values ('sample', '1', 'Sample', now())");
        box(PUBLIC_BOX, "publica", true);
        box(DRAFT_BOX, "rascunho", false);
        item(PUBLIC_ITEM, PUBLIC_BOX, 2);
        item(DRAFT_ITEM, DRAFT_BOX, 99);
        item(LOOSE_ITEM, null, 1);
        jdbc.update("""
                insert into price_snapshot(card_id, source, finish, currency, amount, captured_on)
                values ('sample', 'CARDMARKET', 'NORMAL', 'EUR', 10.00, current_date)
                """);
    }

    @Test
    void anonymousListsNeverIncludeDraftsEvenWhenPublishedFalseIsRequested() throws Exception {
        mvc.perform(get("/api/deck-boxes").param("published", "false"))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].slug").value("publica"));
        mvc.perform(get("/api/collection"))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].notes").doesNotExist())
                .andExpect(jsonPath("$[1].notes").doesNotExist());
        mvc.perform(get("/api/collection").param("deckBoxId", DRAFT_BOX.toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void anonymousDirectReadsAndHeadCannotRevealDrafts() throws Exception {
        for (String path : new String[]{"/api/deck-boxes/rascunho", "/api/deck-boxes/rascunho/cards",
                "/api/deck-boxes/rascunho/value", "/api/collection/" + DRAFT_ITEM}) {
            mvc.perform(get(path)).andExpect(status().isNotFound());
            mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head(path))
                    .andExpect(status().isNotFound());
        }
        mvc.perform(get("/api/collection/" + PUBLIC_ITEM)).andExpect(status().isOk())
                .andExpect(jsonPath("$.notes").doesNotExist());
        mvc.perform(get("/api/collection").param("loose", "true"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(LOOSE_ITEM.toString()))
                .andExpect(jsonPath("$[0].notes").doesNotExist());
        mvc.perform(get("/api/deck-boxes/publica/cards"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].notes").doesNotExist());
    }

    @Test
    void publicTotalsOnlyCountVisibleCopies() throws Exception {
        mvc.perform(get("/api/collection/value")).andExpect(status().isOk())
                .andExpect(jsonPath("$.copies").value(3))
                .andExpect(jsonPath("$.totals[0].amount").value(30.00));
        mvc.perform(get("/api/collection/value").header(AdminKeyFilter.HEADER, ADMIN_KEY))
                .andExpect(status().isOk()).andExpect(jsonPath("$.copies").value(102))
                .andExpect(jsonPath("$.totals[0].amount").value(1020.00));
    }

    @Test
    void validAdminReadsIncludeDraftsAndNotesButAreNotCacheable() throws Exception {
        mvc.perform(get("/api/deck-boxes").header(AdminKeyFilter.HEADER, ADMIN_KEY))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)))
                .andExpect(header().string("Cache-Control", "no-store"));
        mvc.perform(get("/api/collection/" + DRAFT_ITEM).header(AdminKeyFilter.HEADER, ADMIN_KEY))
                .andExpect(status().isOk()).andExpect(jsonPath("$.notes").value("Private note"))
                .andExpect(header().string("Cache-Control", "no-store"));
        mvc.perform(get("/api/deck-boxes/rascunho/cards").header(AdminKeyFilter.HEADER, ADMIN_KEY))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/api/deck-boxes/rascunho/value").header(AdminKeyFilter.HEADER, ADMIN_KEY))
                .andExpect(status().isOk()).andExpect(jsonPath("$.copies").value(99));
    }

    @Test
    void invalidOptionalCredentialsDoNotSilentlyFallBackToPublic() throws Exception {
        mvc.perform(get("/api/collection").header(AdminKeyFilter.HEADER, "wrong"))
                .andExpect(status().isUnauthorized()).andExpect(header().string("Cache-Control", "no-store"));
    }

    private void box(UUID id, String slug, boolean published) {
        jdbc.update("""
                insert into deck_box(id, slug, name, width_mm, height_mm, depth_mm, finish, open_mode,
                  inner_color, tissue_color, published, created_at, updated_at)
                values (?, ?, ?, 80, 95, 70, 'MATTE', 'TOP', '#111111', '#ffffff', ?, now(), now())
                """, id, slug, slug, published);
    }

    private void item(UUID id, UUID box, int quantity) {
        jdbc.update("""
                insert into collection_item(id, card_id, quantity, condition, language, finish, notes,
                  deck_box_id, created_at, updated_at)
                values (?, 'sample', ?, 'MINT', 'pt', 'NORMAL', 'Private note', ?, now(), now())
                """, id, quantity, box);
    }
}
