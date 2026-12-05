package com.kodat.complexhotelsystem.interfaces.Irepository;

import com.kodat.complexhotelsystem.entities.Reservation;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface IReservationRepository {
    List<Reservation> findReservationsByPersonEmail(String email);
    Optional<Reservation> findReservation(long id, String email);
    Optional<Reservation> findReservationForUpdate(long id, String email);
    Reservation createOrEditReservation(Reservation reservation);
    void deleteReservation(long idReservation);
    boolean checkIfThereIsNoTimeColidationWithReservation(Long roomId, LocalDateTime newEnd, LocalDateTime newStart);
}
