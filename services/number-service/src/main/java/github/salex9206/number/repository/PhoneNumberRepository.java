package github.salex9206.number.repository;

import github.salex9206.number.domain.PhoneNumber;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.SearchResult;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PhoneNumberRepository extends JpaRepository<PhoneNumber, UUID> {
    Optional<PhoneNumber> findByE164NumberAndStatusNot(String e164, PhoneNumber.NumberStatus status);
    Optional<PhoneNumber> findByE164Number(String e164);

    List<PhoneNumber> findAllByStatusNotIn(Collection<PhoneNumber.NumberStatus> statuses);
    List<PhoneNumber> findAllByCreatedByAndStatusNotIn(UUID createdBy, Collection<PhoneNumber.NumberStatus> statuses);

    List<PhoneNumber> findAll(Specification<PhoneNumber> spec, Pageable pageable);
}
