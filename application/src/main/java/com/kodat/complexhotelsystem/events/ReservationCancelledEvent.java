package com.kodat.complexhotelsystem.events;

import com.kodat.complexhotelsystem.dtos.ReservationDto;

public record ReservationCancelledEvent(String email, ReservationDto reservation) {
}
