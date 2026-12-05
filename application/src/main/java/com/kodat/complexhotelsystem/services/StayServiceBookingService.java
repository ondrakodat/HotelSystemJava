package com.kodat.complexhotelsystem.services;

import com.kodat.complexhotelsystem.dtos.CreateStayServiceBookingDto;
import com.kodat.complexhotelsystem.dtos.StayServiceBookingDto;
import com.kodat.complexhotelsystem.dtos.StayServiceSlotDto;
import com.kodat.complexhotelsystem.dtos.StayServicesDto;
import com.kodat.complexhotelsystem.entities.Reservation;
import com.kodat.complexhotelsystem.entities.StayServiceBooking;
import com.kodat.complexhotelsystem.enums.StayServiceCategory;
import com.kodat.complexhotelsystem.enums.StayServiceType;
import com.kodat.complexhotelsystem.exceptions.reservation.InvalidStayServiceRequest;
import com.kodat.complexhotelsystem.exceptions.reservation.ReservationNotFoundException;
import com.kodat.complexhotelsystem.interfaces.Irepository.IReservationRepository;
import com.kodat.complexhotelsystem.interfaces.Irepository.IStayServiceBookingRepository;
import com.kodat.complexhotelsystem.interfaces.Iservices.IStayServiceBookingService;
import com.kodat.complexhotelsystem.interfaces.Iservices.Imapper.IStayServiceBookingMapper;
import com.kodat.complexhotelsystem.services.StayServiceCatalog.Schedule;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class StayServiceBookingService implements IStayServiceBookingService {
    private static final ZoneId HOTEL_ZONE = ZoneId.of("Europe/Prague");

    private final IReservationRepository reservations;
    private final IStayServiceBookingRepository bookings;
    private final IStayServiceBookingMapper mapper;
    private final StayServiceCatalog catalog;

    @Override
    @Transactional(readOnly = true)
    public StayServicesDto getBookings(long reservationId, String email) {
        findReservation(reservationId, email);
        return new StayServicesDto(
                catalog.getSchedules().entrySet().stream()
                        .map(entry -> new StayServicesDto.Option(entry.getKey(), entry.getKey().getCategory(),
                                entry.getValue().name(), entry.getValue().capacity() > 0))
                        .toList(),
                bookings.findForReservation(reservationId).stream().map(mapper::toDto).toList()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<StayServiceSlotDto> getAvailableSlots(long reservationId, String email, StayServiceType type, LocalDate date) {
        Reservation reservation = findReservation(reservationId, email);
        LocalDateTime now = LocalDateTime.now(HOTEL_ZONE);
        requireValidStay(reservation, now);
        Schedule schedule = findSchedule(type);
        if (date.isBefore(reservation.getStartOfReservation()) || date.isAfter(reservation.getEndOfReservation())) {
            return List.of();
        }

        LocalDateTime closes = date.atTime(schedule.closes());
        List<StayServiceBooking> activeBookings = bookings.findActiveOverlapping(type, date.atTime(schedule.opens()), closes);
        List<StayServiceSlotDto> slots = new ArrayList<>();
        for (LocalDateTime start = date.atTime(schedule.opens()); !start.plusMinutes(schedule.slotMinutes()).isAfter(closes);
             start = start.plusMinutes(schedule.slotMinutes())) {
            LocalDateTime end = start.plusMinutes(schedule.slotMinutes());
            if (!fitsStay(reservation, now, start, end)) continue;

            int guests = availableGuests(reservation, type, schedule, start, end, activeBookings);
            if (guests > 0) slots.add(new StayServiceSlotDto(start, end, guests));
        }
        return slots;
    }

    @Override
    @Transactional
    public StayServiceBookingDto book(long reservationId, String email, CreateStayServiceBookingDto request) {
        Reservation reservation = reservations.findReservationForUpdate(reservationId, email)
                .orElseThrow(() -> new ReservationNotFoundException("Rezervace nebyla nalezena."));
        requireValidStay(reservation, LocalDateTime.now(HOTEL_ZONE));

        StayServiceType type = request.type();
        Schedule schedule = findSchedule(type);
        LocalDateTime start = request.startsAt();
        if (start.isBefore(reservation.getCheckIn()) || !start.isBefore(reservation.getPlannedCheckOut())) {
            throw new InvalidStayServiceRequest("Vyberte volný termín v průběhu pobytu.");
        }
        LocalDateTime end = start.plusMinutes(schedule.slotMinutes());
        bookings.lockService(type);

        List<StayServiceBooking> overlapping = bookings.findActiveOverlapping(type, start, end);
        for (StayServiceBooking booking : overlapping) {
            if (booking.getReservation().getId().equals(reservation.getId()) && booking.getStartsAt().equals(start)
                    && booking.getGuests() == request.guests()) {
                return mapper.toDto(booking);
            }
        }

        if (!isScheduledSlot(schedule, start, end) || !fitsStay(reservation, LocalDateTime.now(HOTEL_ZONE), start, end)) {
            throw new InvalidStayServiceRequest("Vyberte volný termín v průběhu pobytu.");
        }
        if (request.guests() > availableGuests(reservation, type, schedule, start, end, overlapping)) {
            throw new InvalidStayServiceRequest("Termín už není dostupný pro zadaný počet hostů.");
        }
        return mapper.toDto(bookings.save(new StayServiceBooking(reservation, type, start, end, request.guests())));
    }

    private Reservation findReservation(long reservationId, String email) {
        return reservations.findReservation(reservationId, email)
                .orElseThrow(() -> new ReservationNotFoundException("Rezervace nebyla nalezena."));
    }

    private Schedule findSchedule(StayServiceType type) {
        Schedule schedule = catalog.getSchedules().get(type);
        if (schedule == null || schedule.capacity() == 0) {
            throw new InvalidStayServiceRequest("Služba teď nepřijímá rezervace.");
        }
        return schedule;
    }

    private void requireValidStay(Reservation reservation, LocalDateTime now) {
        if (!reservation.acceptsServiceBookings(now)) {
            throw new InvalidStayServiceRequest("Služby lze rezervovat k platnému pobytu.");
        }
    }

    private boolean fitsStay(Reservation reservation, LocalDateTime now, LocalDateTime start, LocalDateTime end) {
        return !start.isBefore(now) && !start.isBefore(reservation.getCheckIn()) && !end.isAfter(reservation.getPlannedCheckOut());
    }

    private boolean isScheduledSlot(Schedule schedule, LocalDateTime start, LocalDateTime end) {
        Duration offset = Duration.between(schedule.opens(), start.toLocalTime());
        return !offset.isNegative() && offset.getNano() == 0 && offset.getSeconds() % (schedule.slotMinutes() * 60L) == 0
                && !end.isAfter(start.toLocalDate().atTime(schedule.closes()));
    }

    private int availableGuests(Reservation reservation, StayServiceType type, Schedule schedule,
                                LocalDateTime start, LocalDateTime end, List<StayServiceBooking> activeBookings) {
        boolean restaurant = type.getCategory() == StayServiceCategory.RESTAURANT;
        int used = 0;
        for (StayServiceBooking booking : activeBookings) {
            if (!booking.getStartsAt().isBefore(end) || !booking.getEndsAt().isAfter(start)) continue;
            if (booking.getReservation().getId().equals(reservation.getId())) return 0;
            used += restaurant ? 1 : booking.getGuests();
        }

        int remaining = schedule.capacity() - used;
        if (remaining <= 0) return 0;
        int maxGuests = Math.min(schedule.maxGuests(), reservation.getMembers());
        return restaurant ? maxGuests : Math.min(maxGuests, remaining);
    }
}
