package com.kodat.complexhotelsystem.interfaces.Irepository;

import com.kodat.complexhotelsystem.entities.Reservation;

import java.time.LocalDateTime;
import java.util.List;

public interface IReservationRepository {
    List<Reservation> findReservationsByPersonEmail(String email);
    Reservation createOrEditReservation(Reservation reservation);
    void deleteReservation(long idReservation);
    boolean checkIfThereIsNoTimeColidationWithReservation(Long roomId, LocalDateTime newEnd, LocalDateTime newStart);
}
