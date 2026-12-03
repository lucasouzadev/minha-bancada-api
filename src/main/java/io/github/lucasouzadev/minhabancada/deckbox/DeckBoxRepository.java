package io.github.lucasouzadev.minhabancada.deckbox;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeckBoxRepository extends JpaRepository<DeckBox, UUID> {

    @EntityGraph(attributePaths = "tags")
    Optional<DeckBox> findBySlug(String slug);

    boolean existsBySlug(String slug);

    @EntityGraph(attributePaths = "tags")
    List<DeckBox> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = "tags")
    List<DeckBox> findByPublishedTrueOrderByCreatedAtDesc();
}
