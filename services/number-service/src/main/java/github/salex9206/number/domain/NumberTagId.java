package github.salex9206.number.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.*;

import java.io.Serializable;
import java.util.UUID;

@Getter
@Setter
@Embeddable
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class NumberTagId implements Serializable {
    @Column(name = "number_id", nullable = false) private UUID numberId;
    @Column(name = "tag_id",    nullable = false) private UUID tagId;
}
