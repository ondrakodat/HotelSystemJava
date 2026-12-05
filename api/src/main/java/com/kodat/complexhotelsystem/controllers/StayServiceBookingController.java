package com.kodat.complexhotelsystem.controllers;

import com.kodat.complexhotelsystem.dtos.CreateStayServiceBookingDto;
import com.kodat.complexhotelsystem.dtos.StayServiceBookingDto;
import com.kodat.complexhotelsystem.dtos.StayServiceSlotDto;
import com.kodat.complexhotelsystem.dtos.StayServicesDto;
import com.kodat.complexhotelsystem.enums.StayServiceType;
import com.kodat.complexhotelsystem.interfaces.Iservices.IStayServiceBookingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/reservation/{reservationId}/services")
@RequiredArgsConstructor
public class StayServiceBookingController {
    private final IStayServiceBookingService service;

    @GetMapping
    public ResponseEntity<StayServicesDto> getBookings(@PathVariable long reservationId, Authentication auth) {
        return ResponseEntity.ok(service.getBookings(reservationId, auth.getName()));
    }

    @GetMapping("/slots")
    public ResponseEntity<List<StayServiceSlotDto>> getSlots(
            @PathVariable long reservationId,
            @RequestParam StayServiceType type,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            Authentication auth
    ) {
        return ResponseEntity.ok(service.getAvailableSlots(reservationId, auth.getName(), type, date));
    }

    @PutMapping
    public ResponseEntity<StayServiceBookingDto> book(@PathVariable long reservationId,
                                                     @Valid @RequestBody CreateStayServiceBookingDto request,
                                                     Authentication auth) {
        return ResponseEntity.ok(service.book(reservationId, auth.getName(), request));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class})
    public ResponseEntity<String> handleInvalidInput() {
        return ResponseEntity.badRequest().body("Zkontrolujte službu, termín a počet hostů.");
    }
}
