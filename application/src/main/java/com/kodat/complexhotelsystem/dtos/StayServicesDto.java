package com.kodat.complexhotelsystem.dtos;

import com.kodat.complexhotelsystem.enums.StayServiceCategory;
import com.kodat.complexhotelsystem.enums.StayServiceType;

import java.util.List;

public record StayServicesDto(List<Option> options, List<StayServiceBookingDto> bookings) {
    public record Option(StayServiceType type, StayServiceCategory category, String name, boolean bookable) {
    }
}
