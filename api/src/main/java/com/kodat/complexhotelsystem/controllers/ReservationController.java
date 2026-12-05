package com.kodat.complexhotelsystem.controllers;

import com.kodat.complexhotelsystem.dtos.CreateReservationDto;
import com.kodat.complexhotelsystem.dtos.ReservationDto;
import com.kodat.complexhotelsystem.interfaces.Iservices.IReservationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/reservation")
@RequiredArgsConstructor
public class ReservationController {
    private final IReservationService reservationService;

    @GetMapping("/mine")
    public ResponseEntity<List<ReservationDto>> getMyReservations(Authentication auth) {
        return ResponseEntity.ok(reservationService.findReservationsByPersonEmail(auth.getName()));
    }

    @PutMapping("/{id}/cancel")
    public ResponseEntity<ReservationDto> cancelReservation(@PathVariable long id, Authentication auth) {
        return ResponseEntity.ok(reservationService.cancelReservation(id, auth.getName()));
    }

    @PutMapping("/{id}/meal-package")
    public ResponseEntity<ReservationDto> addMealPackage(@PathVariable long id, Authentication auth) {
        return ResponseEntity.ok(reservationService.addMealPackage(id, auth.getName()));
    }

    @PutMapping("/create")
    public ResponseEntity<ReservationDto> createReservation(@Valid @RequestBody CreateReservationDto dto){
        return ResponseEntity.status(HttpStatus.CREATED).body(reservationService.createOrEditReservation(dto));
    }
}
