package io.github.lucasouzadev.minhabancada.collection;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CollectionItemRepository extends JpaRepository<CollectionItem, UUID> {

    @EntityGraph(attributePaths = {"card", "deckBox"})
    Optional<CollectionItem> findWithCardById(UUID id);

    @EntityGraph(attributePaths = {"card", "deckBox"})
    List<CollectionItem> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {"card", "deckBox"})
    List<CollectionItem> findByDeckBoxIdOrderByCreatedAtDesc(UUID deckBoxId);

    @EntityGraph(attributePaths = {"card", "deckBox"})
    List<CollectionItem> findByDeckBoxIsNullOrderByCreatedAtDesc();
}
