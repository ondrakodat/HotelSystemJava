package com.kodat.complexhotelsystem.Repository;

import com.kodat.complexhotelsystem.entities.Reservation;
import com.kodat.complexhotelsystem.interfaces.Irepository.IReservationRepository;
import com.kodat.complexhotelsystem.jpaIRepository.IReservationJpa;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@RequiredArgsConstructor
@Repository
public class ReservationRepository implements IReservationRepository {
    private final IReservationJpa jpaRepository;

    @Override
    public List<Reservation> findReservationsByPersonEmail(String email) {
        return jpaRepository.findByPerson_EmailOrderByStartOfReservationDescIdDesc(email);
    }

    @Override
    public Optional<Reservation> findReservation(long id, String email) {
        return jpaRepository.findByIdAndPerson_Email(id, email);
    }

    @Override
    public Optional<Reservation> findReservationForUpdate(long id, String email) {
        return jpaRepository.findOwnedReservationForUpdate(id, email);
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
        return !jpaRepository.existsByRoom_IdAndCancelledAtIsNullAndCheckInBeforeAndPlannedCheckOutAfter(roomId, newEnd, newStart);
    }
}
