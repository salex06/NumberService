package github.salex9206.number.repository;

import github.salex9206.number.domain.PhoneNumberRating;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PhoneNumberRatingRepository extends JpaRepository<PhoneNumberRating, UUID> {
    Long countByScore(int score);

    Optional<PhoneNumberRating> findByUserIdAndNumberId(UUID userId, UUID numberId);
    List<PhoneNumberRating> findByUserId(UUID userId);
    List<PhoneNumberRating> findByNumberId(UUID numberId);

    void deleteByUserIdAndNumberId(UUID userId, UUID numberId);
}
