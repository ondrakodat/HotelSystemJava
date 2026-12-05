package com.kodat.complexhotelsystem.entities;

import com.kodat.complexhotelsystem.enums.ReservationPayStatus;
import com.kodat.complexhotelsystem.enums.RoomType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Date;

@Entity
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class Reservation {
    public static final int NOTE_MAX_LENGTH = 500;

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;
    @ManyToOne()
    @JoinColumn(name = "person_id", nullable = false)
    private Person person;
    @Column(nullable = false)
    private LocalDate startOfReservation;
    @Column(nullable = false)
    private LocalDate endOfReservation;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReservationPayStatus payed;
    @Column(nullable = false)
    private float totalPrice;
    @Column(nullable = false)
    private int members;
    @Column(nullable = false)
    private LocalDateTime checkIn;
    @Column(nullable = false)
    private LocalDateTime plannedCheckOut;
    private LocalDateTime realCheckOut;
    private LocalDateTime cancelledAt;

    private boolean earlyCheckIn;
    private float earlyCheckInPrice;

    private boolean lateCheckOut;
    private float lateCheckouPrice;

    @ManyToOne
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    private RoomType roomType;

    @Column(length = NOTE_MAX_LENGTH)
    private String note;

    private Boolean mealPackage;

    public void setNote(String note) {
        this.note = note == null || note.isBlank() ? null : note.strip();
    }

    public boolean canBeCancelled(LocalDateTime now) {
        return cancelledAt == null && realCheckOut == null && checkIn.isAfter(now);
    }

    public boolean acceptsServiceBookings(LocalDateTime now) {
        return cancelledAt == null && realCheckOut == null && plannedCheckOut.isAfter(now);
    }
}
