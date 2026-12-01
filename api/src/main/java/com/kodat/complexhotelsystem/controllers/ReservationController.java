package com.kodat.complexhotelsystem.controllers;

import com.kodat.complexhotelsystem.dtos.CreateReservationDto;
import com.kodat.complexhotelsystem.dtos.ReservationDto;
import com.kodat.complexhotelsystem.interfaces.Iservices.IReservationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reservation")
@RequiredArgsConstructor
public class ReservationController {
    private final IReservationService reservationService;

    @PutMapping("/create")
    public ResponseEntity<ReservationDto> createReservation(@RequestBody CreateReservationDto dto){
        return ResponseEntity.status(HttpStatus.CREATED).body(reservationService.createOrEditReservation(dto));
    }
}
