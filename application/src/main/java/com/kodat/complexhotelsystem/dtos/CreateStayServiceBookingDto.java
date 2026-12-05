package com.kodat.complexhotelsystem.dtos;

import com.kodat.complexhotelsystem.enums.StayServiceType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDateTime;

public record CreateStayServiceBookingDto(@NotNull StayServiceType type, @NotNull LocalDateTime startsAt,
                                          @NotNull @Positive Integer guests) {
}
