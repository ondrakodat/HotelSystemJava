package com.kodat.complexhotelsystem.entities;

import com.kodat.complexhotelsystem.enums.StayServiceType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDateTime;

@Entity
@Getter
@NoArgsConstructor
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"reservation_id", "service_type", "starts_at"}))
public class StayServiceBooking {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reservation_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Reservation reservation;

    @Enumerated(EnumType.STRING)
    @Column(name = "service_type", nullable = false)
    private StayServiceType type;

    @Column(name = "starts_at", nullable = false)
    private LocalDateTime startsAt;
    @Column(nullable = false)
    private LocalDateTime endsAt;
    @Column(nullable = false)
    private int guests;

    public StayServiceBooking(Reservation reservation, StayServiceType type, LocalDateTime startsAt,
                              LocalDateTime endsAt, int guests) {
        this.reservation = reservation;
        this.type = type;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.guests = guests;
    }
}
