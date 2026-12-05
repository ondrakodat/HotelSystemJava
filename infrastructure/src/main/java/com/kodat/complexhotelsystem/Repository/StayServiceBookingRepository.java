package com.kodat.complexhotelsystem.Repository;

import com.kodat.complexhotelsystem.entities.StayServiceBooking;
import com.kodat.complexhotelsystem.enums.StayServiceType;
import com.kodat.complexhotelsystem.interfaces.Irepository.IStayServiceBookingRepository;
import com.kodat.complexhotelsystem.jpaIRepository.IStayServiceBookingJpa;
import com.kodat.complexhotelsystem.jpaIRepository.IStayServiceResourceJpa;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class StayServiceBookingRepository implements IStayServiceBookingRepository {
    private final IStayServiceBookingJpa bookings;
    private final IStayServiceResourceJpa resources;

    @Override
    public void lockService(StayServiceType type) {
        resources.findByType(type).orElseThrow(() -> new IllegalStateException("Missing stay service " + type));
    }

    @Override
    public List<StayServiceBooking> findForReservation(long reservationId) {
        return bookings.findByReservation_IdOrderByStartsAtAscIdAsc(reservationId);
    }

    @Override
    public List<StayServiceBooking> findActiveOverlapping(StayServiceType type, LocalDateTime start, LocalDateTime end) {
        return bookings.findActiveOverlapping(type, start, end);
    }

    @Override
    public StayServiceBooking save(StayServiceBooking booking) {
        return bookings.save(booking);
    }
}
