package com.kodat.complexhotelsystem.jpaIRepository;

import com.kodat.complexhotelsystem.entities.StayServiceBooking;
import com.kodat.complexhotelsystem.enums.StayServiceType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface IStayServiceBookingJpa extends JpaRepository<StayServiceBooking, Long> {
    List<StayServiceBooking> findByReservation_IdOrderByStartsAtAscIdAsc(long reservationId);

    @Query("""
            select booking from StayServiceBooking booking
            join booking.reservation reservation
            where booking.type = :type
              and booking.startsAt < :end and booking.endsAt > :start
              and reservation.cancelledAt is null and reservation.realCheckOut is null
            """)
    List<StayServiceBooking> findActiveOverlapping(@Param("type") StayServiceType type,
                                                   @Param("start") LocalDateTime start,
                                                   @Param("end") LocalDateTime end);
}
