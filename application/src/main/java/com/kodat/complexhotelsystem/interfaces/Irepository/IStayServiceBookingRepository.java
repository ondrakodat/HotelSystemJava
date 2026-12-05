package com.kodat.complexhotelsystem.interfaces.Irepository;

import com.kodat.complexhotelsystem.entities.StayServiceBooking;
import com.kodat.complexhotelsystem.enums.StayServiceType;

import java.time.LocalDateTime;
import java.util.List;

public interface IStayServiceBookingRepository {
    void lockService(StayServiceType type);
    List<StayServiceBooking> findForReservation(long reservationId);
    List<StayServiceBooking> findActiveOverlapping(StayServiceType type, LocalDateTime start, LocalDateTime end);
    StayServiceBooking save(StayServiceBooking booking);
}
