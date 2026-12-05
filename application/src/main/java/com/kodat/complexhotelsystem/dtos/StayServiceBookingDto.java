package com.kodat.complexhotelsystem.dtos;

import com.kodat.complexhotelsystem.enums.StayServiceType;

import java.time.LocalDateTime;

public record StayServiceBookingDto(Long id, StayServiceType type, LocalDateTime startsAt,
                                    LocalDateTime endsAt, int guests) {
}
