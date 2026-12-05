package com.kodat.complexhotelsystem.dtos;

import java.time.LocalDateTime;

public record StayServiceSlotDto(LocalDateTime startsAt, LocalDateTime endsAt, int availableGuests) {
}
