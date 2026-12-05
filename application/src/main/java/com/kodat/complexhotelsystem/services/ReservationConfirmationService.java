package com.kodat.complexhotelsystem.services;

import com.kodat.complexhotelsystem.dtos.ReservationDto;
import com.kodat.complexhotelsystem.events.ReservationCancelledEvent;
import com.kodat.complexhotelsystem.events.ReservationCreatedEvent;
import com.kodat.complexhotelsystem.interfaces.IEmail.IEmailSender;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;

import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;

@Service
@Slf4j
@RequiredArgsConstructor
public class ReservationConfirmationService {
    private static final Locale CZECH = Locale.of("cs", "CZ");
    private static final DateTimeFormatter STAY_TIME = DateTimeFormatter.ofPattern("d. M. uuuu 'v' HH:mm", CZECH);

    private final IEmailSender emailSender;

    @TransactionalEventListener
    public void sendConfirmation(ReservationCreatedEvent event) {
        ReservationDto reservation = event.reservation();
        try {
            String roomType = switch (reservation.getRoomType()) {
                case SINGLE_BED -> "Jednolůžkový pokoj";
                case DOUBLE_BED -> "Dvoulůžkový pokoj";
                case FAMILY -> "Rodinný pokoj";
                case APARTMA -> "Apartmá";
            };
            String html = emailSender.renderEmail("emails/reservation_confirmation", Map.of(
                    "reservationId", reservation.getId(),
                    "roomType", roomType,
                    "checkIn", STAY_TIME.format(reservation.getCheckIn()),
                    "checkOut", STAY_TIME.format(reservation.getPlannedCheckOut()),
                    "members", reservation.getMembers(),
                    "mealPackage", reservation.isMealPackage(),
                    "totalPrice", NumberFormat.getCurrencyInstance(CZECH).format(reservation.getTotalPrice())
            ));

            emailSender.sendHtmlEmail("Potvrzení rezervace č. " + reservation.getId(), event.email(), html);
        } catch (RuntimeException exception) {
            log.error("Could not send confirmation for reservation {}", reservation.getId(), exception);
        }
    }

    @TransactionalEventListener
    public void sendCancellationConfirmation(ReservationCancelledEvent event) {
        ReservationDto reservation = event.reservation();
        try {
            String html = emailSender.renderEmail("emails/reservation_cancellation", Map.of(
                    "reservationId", reservation.getId(),
                    "checkIn", STAY_TIME.format(reservation.getCheckIn()),
                    "checkOut", STAY_TIME.format(reservation.getPlannedCheckOut())
            ));

            emailSender.sendHtmlEmail("Potvrzení storna rezervace č. " + reservation.getId(), event.email(), html);
        } catch (RuntimeException exception) {
            log.error("Could not send cancellation confirmation for reservation {}", reservation.getId(), exception);
        }
    }
}
