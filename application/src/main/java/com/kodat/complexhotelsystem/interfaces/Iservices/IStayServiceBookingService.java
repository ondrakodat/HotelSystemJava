package com.kodat.complexhotelsystem.interfaces.Iservices;

import com.kodat.complexhotelsystem.dtos.CreateStayServiceBookingDto;
import com.kodat.complexhotelsystem.dtos.StayServiceBookingDto;
import com.kodat.complexhotelsystem.dtos.StayServicesDto;
import com.kodat.complexhotelsystem.dtos.StayServiceSlotDto;
import com.kodat.complexhotelsystem.enums.StayServiceType;

import java.time.LocalDate;
import java.util.List;

public interface IStayServiceBookingService {
    StayServicesDto getBookings(long reservationId, String email);
    List<StayServiceSlotDto> getAvailableSlots(long reservationId, String email, StayServiceType type, LocalDate date);
    StayServiceBookingDto book(long reservationId, String email, CreateStayServiceBookingDto request);
}
