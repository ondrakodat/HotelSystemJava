package com.kodat.complexhotelsystem.jpaIRepository;

import com.kodat.complexhotelsystem.entities.Reservation;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface IReservationJpa extends JpaRepository<Reservation, Long> {

    @EntityGraph(attributePaths = "room")
    List<Reservation> findByPerson_EmailOrderByStartOfReservationDescIdDesc(String email);

    boolean existsByRoom_IdAndCheckInBeforeAndPlannedCheckOutAfter(
            Long roomId,
            LocalDateTime newCheckOut,
            LocalDateTime newCheckIn
    );


}
