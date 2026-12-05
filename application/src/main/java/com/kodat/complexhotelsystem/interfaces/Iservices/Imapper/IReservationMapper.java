package com.kodat.complexhotelsystem.interfaces.Iservices.Imapper;

import com.kodat.complexhotelsystem.dtos.CreateReservationDto;
import com.kodat.complexhotelsystem.dtos.ReservationDto;
import com.kodat.complexhotelsystem.entities.Reservation;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface IReservationMapper {
    //@Mapping(source = "person.id", target = "personId")
    @Mapping(source = "room.id", target = "roomId")
    @Mapping(target = "roomType", source = "roomType",
            defaultExpression = "java(reservation.getRoom() == null ? null : reservation.getRoom().getType())")
    @Mapping(source = "payed", target = "paymentStatus")
    @Mapping(target = "cancellable", ignore = true)
    @Mapping(target = "servicesAvailable", ignore = true)
    ReservationDto toReservationDto (Reservation reservation);
    @Mapping(target = "person", ignore = true)
    @Mapping(target = "room", ignore = true)
    @Mapping(target = "cancelledAt", ignore = true)
    Reservation toEntity(ReservationDto reservationDto);
    @Mapping(target = "person", ignore = true)
    @Mapping(target = "room", ignore = true)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "payed", constant = "UNPAID")
    @Mapping(target = "totalPrice", ignore = true)
    @Mapping(target = "checkIn", ignore = true)
    @Mapping(target = "plannedCheckOut", ignore = true)
    @Mapping(target = "realCheckOut", ignore = true)
    @Mapping(target = "cancelledAt", ignore = true)
    Reservation toEntity(CreateReservationDto dto);
}
