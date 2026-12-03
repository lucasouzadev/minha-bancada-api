package io.github.lucasouzadev.minhabancada.catalog;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CatalogCardRepository extends JpaRepository<CatalogCard, String> {

    /** Só as cartas que alguém tem na coleção entram na busca diária de preços. */
    @Query("select c from CatalogCard c where exists (select 1 from CollectionItem i where i.card = c) order by c.id")
    List<CatalogCard> findAllInCollection();
}
