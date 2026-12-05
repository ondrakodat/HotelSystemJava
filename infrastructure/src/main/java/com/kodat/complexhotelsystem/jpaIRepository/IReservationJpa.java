package com.kodat.complexhotelsystem.jpaIRepository;

import com.kodat.complexhotelsystem.entities.Reservation;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface IReservationJpa extends JpaRepository<Reservation, Long> {

    @EntityGraph(attributePaths = "room")
    List<Reservation> findByPerson_EmailOrderByStartOfReservationDescIdDesc(String email);

    Optional<Reservation> findByIdAndPerson_Email(long id, String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select reservation from Reservation reservation
            where reservation.id = :id
              and reservation.person.id = (select person.id from Person person where person.email = :email)
            """)
    Optional<Reservation> findOwnedReservationForUpdate(@Param("id") long id, @Param("email") String email);

    boolean existsByRoom_IdAndCancelledAtIsNullAndCheckInBeforeAndPlannedCheckOutAfter(
            Long roomId,
            LocalDateTime newCheckOut,
            LocalDateTime newCheckIn
    );


}
