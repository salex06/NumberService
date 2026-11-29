package github.salex9206.number.repository;


import github.salex9206.number.domain.Tag;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TagRepository extends JpaRepository<Tag, UUID> {

    Optional<Tag> findByCode(String code);

    boolean existsByCode(String code);

    List<Tag> findByCodeIn(Collection<String> codes);

    List<Tag> findAllByOrderByCodeAsc();
}
