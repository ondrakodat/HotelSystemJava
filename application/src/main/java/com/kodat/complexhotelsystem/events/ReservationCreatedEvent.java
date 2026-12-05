package com.kodat.complexhotelsystem.events;

import com.kodat.complexhotelsystem.dtos.ReservationDto;

public record ReservationCreatedEvent(String email, ReservationDto reservation) {
}
