package github.salex9206.repository;

import github.salex9206.domain.Comment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface CommentRepository extends JpaRepository<Comment, UUID> {

    Page<Comment> findByNumberId(UUID numberId, Pageable pageable);
    List<Comment> findByUserId(UUID userId);

    long countByNumberId(UUID numberId);

    boolean existsByIdAndUserId(UUID id, UUID userId);

    @Modifying
    @Query("UPDATE Comment c SET c.userId = NULL, " +
            "c.authorDisplayName = :anonymizedName, " +
            "c.authorAvatarUrl = NULL " +
            "WHERE c.userId = :userId")
    int anonymizeByUserId(@Param("userId") UUID userId,
                          @Param("anonymizedName") String anonymizedName);

    @Modifying
    @Query("DELETE FROM Comment c WHERE c.numberId = :numberId")
    int deleteByNumberId(@Param("numberId") UUID numberId);
}