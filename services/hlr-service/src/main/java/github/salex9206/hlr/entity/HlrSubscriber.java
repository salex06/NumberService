package github.salex9206.hlr.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Generated;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.generator.EventType;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Getter
@Setter
@Entity
@Table(name = "hlr_subscribers")
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class HlrSubscriber {

    public enum LiveStatus { LIVE, ABSENT, UNKNOWN }

    @Id
    @Column(name = "e164_number", length = 20)
    private String e164Number;

    @Column(nullable = false, length = 20)
    private String imsi;

    @Column(nullable = false, length = 3)
    private String mcc;

    @Column(nullable = false, length = 3)
    private String mnc;

    @Column(name = "origin_network", nullable = false, length = 100)
    private String originNetwork;

    @Column(name = "current_network", nullable = false, length = 100)
    private String currentNetwork;

    @Column(name = "msc_address", length = 100)
    private String mscAddress;

    @Column(name = "is_ported", nullable = false)
    private boolean ported;

    @Column(name = "is_roaming", nullable = false)
    private boolean roaming;

    /** ISO 3166-1 alpha-2: "RU", "DE". */
    @Column(name = "home_country", columnDefinition = "CHAR(2)")
    @JdbcTypeCode(SqlTypes.CHAR)
    private String homeCountry;

    /** "Moscow", "Berlin". */
    @Column(name = "home_city", nullable = false, length = 100)
    private String homeCity;

    @Column(name = "roaming_country", columnDefinition = "CHAR(2)")
    @JdbcTypeCode(SqlTypes.CHAR)
    private String roamingCountry;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "live_status", nullable = false, columnDefinition = "live_status_enum")
    private LiveStatus liveStatus;

    /** Текущий город (может отличаться от home_city в роуминге). */
    @Column(length = 100)
    private String location;

    /** Когда состояние абонента реально изменилось (триггер БД). */
    @Column(name = "last_updated_at", nullable = false, insertable = false, updatable = false)
    @Generated(event = {EventType.INSERT, EventType.UPDATE})
    private Instant lastUpdatedAt;

    /** Когда последний раз выполнялся lookup (обновляется сервисом). */
    @Column(name = "simulated_at")
    private Instant simulatedAt;
}