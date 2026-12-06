package github.salex9206.number.repository;

import github.salex9206.number.domain.NumberTag;
import github.salex9206.number.domain.NumberTagId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
public interface NumberTagRepository extends JpaRepository<NumberTag, NumberTagId> {

    @Modifying
    @Query("DELETE FROM NumberTag nt WHERE nt.id.numberId = :numberId")
    int deleteByNumberId(@Param("numberId") UUID numberId);

    @Query(value = """
        SELECT t.code FROM tags t
        JOIN number_tags nt ON nt.tag_id = t.id
        WHERE nt.number_id = :numberId
        ORDER BY t.code
        """, nativeQuery = true)
    List<String> findTagCodesByNumberId(@Param("numberId") UUID numberId);

    @Query(value = """
        SELECT t.label FROM tags t
        JOIN number_tags nt ON nt.tag_id = t.id
        WHERE nt.number_id = :numberId
        ORDER BY t.label
        """, nativeQuery = true)
    List<String> findTagLabelsByNumberId(@Param("numberId") UUID numberId);

    @Query(value = "SELECT nt.number_id FROM number_tags nt WHERE nt.tag_id = :tagId", nativeQuery = true)
    List<UUID> findNumberIdsByTagId(@Param("tagId") UUID tagId);
}
