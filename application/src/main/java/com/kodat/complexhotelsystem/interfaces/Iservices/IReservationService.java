package com.kodat.complexhotelsystem.interfaces.Iservices;

import com.kodat.complexhotelsystem.dtos.CreateReservationDto;
import com.kodat.complexhotelsystem.dtos.ReservationDto;

import java.util.List;

public interface IReservationService {
    List<ReservationDto> findReservationsByPersonEmail(String email);
    ReservationDto createOrEditReservation(CreateReservationDto reservation);
    ReservationDto cancelReservation(long id, String email);
    ReservationDto addMealPackage(long id, String email);
    void deleteReservation(long id);
}
