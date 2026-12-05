package com.kodat.complexhotelsystem.interfaces.Iservices.Imapper;

import com.kodat.complexhotelsystem.dtos.StayServiceBookingDto;
import com.kodat.complexhotelsystem.entities.StayServiceBooking;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface IStayServiceBookingMapper {
    StayServiceBookingDto toDto(StayServiceBooking booking);
}
