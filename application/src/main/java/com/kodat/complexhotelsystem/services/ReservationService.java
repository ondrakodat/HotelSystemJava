package com.kodat.complexhotelsystem.services;

import com.kodat.complexhotelsystem.dtos.CreateReservationDto;
import com.kodat.complexhotelsystem.dtos.ReservationDto;
import com.kodat.complexhotelsystem.entities.Reservation;
import com.kodat.complexhotelsystem.entities.Room;
import com.kodat.complexhotelsystem.enums.RoomState;
import com.kodat.complexhotelsystem.events.ReservationCancelledEvent;
import com.kodat.complexhotelsystem.events.ReservationCreatedEvent;
import com.kodat.complexhotelsystem.exceptions.reservation.InvalidReservationCancellation;
import com.kodat.complexhotelsystem.exceptions.reservation.InvalidReservationCreating;
import com.kodat.complexhotelsystem.exceptions.reservation.InvalidStayServiceRequest;
import com.kodat.complexhotelsystem.exceptions.reservation.ReservationNotFoundException;
import com.kodat.complexhotelsystem.interfaces.Irepository.IPersonRepository;
import com.kodat.complexhotelsystem.interfaces.Irepository.IReservationRepository;
import com.kodat.complexhotelsystem.interfaces.Irepository.IRoomRepository;
import com.kodat.complexhotelsystem.interfaces.Iservices.IReservationService;
import com.kodat.complexhotelsystem.interfaces.Iservices.Imapper.IReservationMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReservationService implements IReservationService {
    private static final ZoneId HOTEL_ZONE = ZoneId.of("Europe/Prague");

    private final IReservationRepository reservationRepository;
    private final IRoomRepository roomRepository;
    private final IReservationMapper mapper;
    private final IPersonRepository personRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    @Override
    public List<ReservationDto> findReservationsByPersonEmail(String email) {
        LocalDateTime now = LocalDateTime.now(HOTEL_ZONE);
        return reservationRepository.findReservationsByPersonEmail(email).stream()
                .map(reservation -> toReservationDto(reservation, now))
                .toList();
    }

    @Transactional
    @Override
    public ReservationDto cancelReservation(long id, String email) {
        Reservation reservation = findReservationForUpdate(id, email);
        LocalDateTime now = LocalDateTime.now(HOTEL_ZONE);
        if (reservation.getCancelledAt() != null) {
            return toReservationDto(reservation, now);
        }
        if (!reservation.canBeCancelled(now)) {
            throw new InvalidReservationCancellation("Rezervaci lze stornovat před plánovaným příjezdem.");
        }

        reservation.setCancelledAt(now.truncatedTo(ChronoUnit.SECONDS));
        ReservationDto cancelled = toReservationDto(reservationRepository.createOrEditReservation(reservation), now);
        eventPublisher.publishEvent(new ReservationCancelledEvent(reservation.getPerson().getEmail(), cancelled));
        return cancelled;
    }

    @Transactional
    @Override
    public ReservationDto addMealPackage(long id, String email) {
        Reservation reservation = findReservationForUpdate(id, email);
        LocalDateTime now = LocalDateTime.now(HOTEL_ZONE);
        if (!reservation.acceptsServiceBookings(now)) {
            throw new InvalidStayServiceRequest("Stravovací balíček lze přidat k platnému pobytu.");
        }

        if (!Boolean.TRUE.equals(reservation.getMealPackage())) {
            reservation.setMealPackage(true);
            reservation = reservationRepository.createOrEditReservation(reservation);
        }
        return toReservationDto(reservation, now);
    }

    private Reservation findReservationForUpdate(long id, String email) {
        return reservationRepository.findReservationForUpdate(id, email)
                .orElseThrow(() -> new ReservationNotFoundException("Rezervace nebyla nalezena."));
    }

    private ReservationDto toReservationDto(Reservation reservation, LocalDateTime now) {
        ReservationDto dto = mapper.toReservationDto(reservation);
        dto.setCancellable(reservation.canBeCancelled(now));
        dto.setServicesAvailable(reservation.acceptsServiceBookings(now));
        return dto;
    }

    @Transactional
    @Override
    public ReservationDto createOrEditReservation(CreateReservationDto dto) {
        //TODO
        Reservation reservation = mapper.toEntity(dto);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        reservation.setPerson(personRepository.findPersonByEmail(auth.getName()));


        if (!reservation.getStartOfReservation().isBefore(reservation.getEndOfReservation())){
            throw new InvalidReservationCreating("End of reservation can't be before start!");

        }else if(reservation.getStartOfReservation().isBefore(LocalDate.now())){
            throw new InvalidReservationCreating("Start of reservation can't be in past");

        }else {
            LocalDateTime plannedCheckIn = getPlannedCheckIn(reservation);
            LocalDateTime plannedCheckOut = getPlannedCheckOut(reservation);
            reservation.setCheckIn(plannedCheckIn);
            reservation.setPlannedCheckOut(plannedCheckOut);
            for (Room r : roomRepository
                    .findRoomsByTypeAndCapacity(
                            reservation.getRoomType(),
                            reservation.getMembers(),
                            RoomState.AVAILABLE)) {
                if (reservationRepository
                        .checkIfThereIsNoTimeColidationWithReservation(
                                r.getId(),
                                plannedCheckOut,
                                plannedCheckIn
                        )) {

                    reservation.setTotalPrice(buildTotalPrice(reservation, r.getPrice()));


                    reservation.setRoom(r);

                    ReservationDto created = toReservationDto(
                            reservationRepository.createOrEditReservation(reservation), LocalDateTime.now(HOTEL_ZONE));
                    eventPublisher.publishEvent(new ReservationCreatedEvent(reservation.getPerson().getEmail(), created));
                    return created;
                }
            }
            throw new InvalidReservationCreating("Can't find empty room for reservation try again later!");
        }
    }

    private float buildTotalPrice(Reservation reservation, float roomPrice){
        int dayCount = (int)ChronoUnit.DAYS.between(reservation.getStartOfReservation(), reservation.getEndOfReservation());
        float totalPrice = 0;

        totalPrice += roomPrice * dayCount;
        if(reservation.isEarlyCheckIn())
            totalPrice += reservation.getEarlyCheckInPrice();
        if(reservation.isLateCheckOut())
            totalPrice += reservation.getLateCheckouPrice();

        return totalPrice;
    }
    private LocalDateTime getPlannedCheckIn(Reservation reservation) {
        LocalTime checkInTime = reservation.isEarlyCheckIn()
                ? LocalTime.of(10, 0)
                : LocalTime.of(14, 0);

        return LocalDateTime.of(
                reservation.getStartOfReservation(),
                checkInTime
        );
    }

    private LocalDateTime getPlannedCheckOut(Reservation reservation) {
        LocalTime checkOutTime = reservation.isLateCheckOut()
                ? LocalTime.of(15, 0)
                : LocalTime.of(11, 0);

        return LocalDateTime.of(
                reservation.getEndOfReservation(),
                checkOutTime
        );
    }

    private Room findAvailableRoom(){

        return null;
    }


    @Override
    public void deleteReservation(long id) {
        reservationRepository.deleteReservation(id);
    }
}
