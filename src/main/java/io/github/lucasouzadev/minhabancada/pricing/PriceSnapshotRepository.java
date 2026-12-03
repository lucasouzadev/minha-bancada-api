package io.github.lucasouzadev.minhabancada.pricing;

import io.github.lucasouzadev.minhabancada.collection.CardFinish;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PriceSnapshotRepository extends JpaRepository<PriceSnapshot, Long> {

    Optional<PriceSnapshot> findByCardIdAndSourceAndFinishAndCapturedOn(
            String cardId, PriceSource source, CardFinish finish, LocalDate capturedOn);

    @Query("""
            select p from PriceSnapshot p
            where p.card.id = :cardId and p.capturedOn between :from and :to
            order by p.capturedOn, p.source, p.finish
            """)
    List<PriceSnapshot> history(@Param("cardId") String cardId,
                                @Param("from") LocalDate from,
                                @Param("to") LocalDate to);

    /** O preço mais recente de cada carta, fonte e acabamento. */
    @Query("""
            select p from PriceSnapshot p
            where p.card.id in :cardIds
              and p.capturedOn = (
                select max(q.capturedOn) from PriceSnapshot q
                where q.card = p.card and q.source = p.source and q.finish = p.finish)
            """)
    List<PriceSnapshot> latestFor(@Param("cardIds") Collection<String> cardIds);
}
