package com.kodat.complexhotelsystem.Repository;

import com.kodat.complexhotelsystem.entities.Reservation;
import com.kodat.complexhotelsystem.interfaces.Irepository.IReservationRepository;
import com.kodat.complexhotelsystem.jpaIRepository.IReservationJpa;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@RequiredArgsConstructor
@Repository
public class ReservationRepository implements IReservationRepository {
    private final IReservationJpa jpaRepository;

    @Override
    public List<Reservation> findReservationsByPersonEmail(String email) {
        return jpaRepository.findByPerson_EmailOrderByStartOfReservationDescIdDesc(email);
    }


    @Override
    public Reservation createOrEditReservation(Reservation reservation) {
        return jpaRepository.save(reservation);
    }

    @Override
    public void deleteReservation(long idReservation) {
        jpaRepository.deleteById(idReservation);
    }

    public boolean checkIfThereIsNoTimeColidationWithReservation(Long roomId, LocalDateTime newEnd, LocalDateTime newStart){
        return !jpaRepository.existsByRoom_IdAndCheckInBeforeAndPlannedCheckOutAfter(roomId, newEnd, newStart);
    }
}
