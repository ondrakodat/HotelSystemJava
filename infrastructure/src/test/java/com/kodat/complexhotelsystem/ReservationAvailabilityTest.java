package com.kodat.complexhotelsystem;

import com.kodat.complexhotelsystem.Repository.PersonRepository;
import com.kodat.complexhotelsystem.Repository.ReservationRepository;
import com.kodat.complexhotelsystem.Repository.RoomRepository;
import com.kodat.complexhotelsystem.dtos.CreateReservationDto;
import com.kodat.complexhotelsystem.dtos.ReservationDto;
import com.kodat.complexhotelsystem.entities.Person;
import com.kodat.complexhotelsystem.entities.Room;
import com.kodat.complexhotelsystem.enums.ReservationPayStatus;
import com.kodat.complexhotelsystem.enums.RoomState;
import com.kodat.complexhotelsystem.enums.RoomType;
import com.kodat.complexhotelsystem.exceptions.reservation.InvalidReservationCreating;
import com.kodat.complexhotelsystem.interfaces.IEmail.IEmailSender;
import com.kodat.complexhotelsystem.interfaces.Iservices.Imapper.IReservationMapperImpl;
import com.kodat.complexhotelsystem.jpaIRepository.IRoomJpa;
import com.kodat.complexhotelsystem.services.ReservationConfirmationService;
import com.kodat.complexhotelsystem.services.ReservationService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@DataJpaTest
@ContextConfiguration(classes = ReservationAvailabilityTest.TestConfiguration.class)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class ReservationAvailabilityTest {
    @Autowired EntityManager entityManager;
    @Autowired PlatformTransactionManager transactionManager;
    @Autowired ReservationService reservationService;
    @MockitoBean IEmailSender emailSender;

    @Test
    void booksAnEmptyRoomAndRejectsAnOverlappingStay() {
        String email = createGuestAndRoom(101, RoomType.SINGLE_BED);
        LocalDate start = LocalDate.now().plusDays(7);
        LocalDate end = start.plusDays(2);

        ReservationDto first = book(email, RoomType.SINGLE_BED, start, end, false);

        assertNotNull(first.getId());
        assertEquals(ReservationPayStatus.UNPAID, first.getPaymentStatus());
        assertThrows(InvalidReservationCreating.class,
                () -> book(email, RoomType.SINGLE_BED, end, end.plusDays(1), true));
        ReservationDto next = book(email, RoomType.SINGLE_BED, end, end.plusDays(1), false);
        assertEquals(first.getRoomId(), next.getRoomId());
    }

    @Test
    void simultaneousRequestsCanOnlyBookTheRoomOnce() throws Exception {
        String email = createGuestAndRoom(102, RoomType.DOUBLE_BED);
        LocalDate start = LocalDate.now().plusDays(7);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);

        try (var executor = Executors.newFixedThreadPool(2)) {
            var requests = java.util.stream.IntStream.range(0, 2).mapToObj(ignored -> executor.submit(() -> {
                ready.countDown();
                assertTrue(go.await(5, TimeUnit.SECONDS));
                try {
                    book(email, RoomType.DOUBLE_BED, start, start.plusDays(1), false);
                    return true;
                } catch (InvalidReservationCreating expected) {
                    return false;
                }
            })).toList();

            assertTrue(ready.await(5, TimeUnit.SECONDS));
            go.countDown();
            assertNotEquals(requests.get(0).get(10, TimeUnit.SECONDS), requests.get(1).get(10, TimeUnit.SECONDS));
        }
    }

    @Test
    void sendsConfirmationToTheGuestAfterTheReservationCommits() {
        String email = createGuestAndRoom(103, RoomType.FAMILY);
        LocalDate start = LocalDate.now().plusDays(7);
        renderEmailTemplate("emails/reservation_confirmation");

        ReservationDto reservation = new TransactionTemplate(transactionManager).execute(status -> {
            ReservationDto created = book(email, RoomType.FAMILY, start, start.plusDays(2), true);
            verifyNoInteractions(emailSender);
            return created;
        });

        ArgumentCaptor<String> html = ArgumentCaptor.forClass(String.class);
        verify(emailSender).sendHtmlEmail(eq("Potvrzení rezervace č. " + reservation.getId()), eq(email), html.capture());
        assertTrue(html.getValue().contains("Rodinný pokoj"));
        assertTrue(html.getValue().contains("10:00"));
        assertTrue(html.getValue().contains("Kč"));
    }

    @Test
    void doesNotSendConfirmationForARolledBackReservation() {
        String email = createGuestAndRoom(104, RoomType.APARTMA);
        LocalDate start = LocalDate.now().plusDays(7);

        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            book(email, RoomType.APARTMA, start, start.plusDays(1), false);
            status.setRollbackOnly();
        });

        verifyNoInteractions(emailSender);
    }

    @Test
    void cancellationFreesTheRoomAndKeepsTheOriginalReservationInHistory() {
        String email = createGuestAndRoom(105, RoomType.APARTMA);
        LocalDate arrival = LocalDate.now().plusDays(90);
        LocalDate departure = arrival.plusDays(2);
        ReservationDto created = book(email, RoomType.APARTMA, arrival, departure, false);

        ReservationDto cancelled = reservationService.cancelReservation(created.getId(), email);
        ReservationDto repeated = reservationService.cancelReservation(created.getId(), email);
        ReservationDto rebooked = book(email, RoomType.APARTMA, arrival, departure, false);

        assertNotNull(cancelled.getCancelledAt());
        assertFalse(cancelled.isCancellable());
        assertEquals(cancelled.getCancelledAt(), repeated.getCancelledAt());
        assertEquals(created.getRoomId(), rebooked.getRoomId());
        assertNotEquals(created.getId(), rebooked.getId());
        assertTrue(reservationService.findReservationsByPersonEmail(email).stream()
                .anyMatch(reservation -> created.getId().equals(reservation.getId())
                        && cancelled.getCancelledAt().equals(reservation.getCancelledAt())));
    }

    @Test
    void sendsCancellationConfirmationOnlyOnceAndOnlyAfterCommit() {
        String email = createGuestAndRoom(106, RoomType.APARTMA);
        LocalDate arrival = LocalDate.now().plusDays(120);
        LocalDate departure = arrival.plusDays(2);
        ReservationDto reservation = book(email, RoomType.APARTMA, arrival, departure, true);
        clearInvocations(emailSender);
        renderEmailTemplate("emails/reservation_cancellation");

        TransactionTemplate transactions = new TransactionTemplate(transactionManager);
        transactions.executeWithoutResult(status -> {
            reservationService.cancelReservation(reservation.getId(), email);
            status.setRollbackOnly();
        });
        verifyNoInteractions(emailSender);

        transactions.executeWithoutResult(status -> {
            reservationService.cancelReservation(reservation.getId(), email);
            verifyNoInteractions(emailSender);
        });
        reservationService.cancelReservation(reservation.getId(), email);

        ArgumentCaptor<String> html = ArgumentCaptor.forClass(String.class);
        verify(emailSender).sendHtmlEmail(eq("Potvrzení storna rezervace č. " + reservation.getId()), eq(email), html.capture());
        DateTimeFormatter stayDate = DateTimeFormatter.ofPattern("d. M. uuuu");
        assertTrue(html.getValue().contains("<td>" + reservation.getId() + "</td>"));
        assertTrue(html.getValue().contains(stayDate.format(arrival) + " v 10:00"));
        assertTrue(html.getValue().contains(stayDate.format(departure) + " v 11:00"));
    }

    private void renderEmailTemplate(String template) {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        SpringTemplateEngine templateEngine = new SpringTemplateEngine();
        templateEngine.setTemplateResolver(resolver);
        when(emailSender.renderEmail(eq(template), anyMap())).thenAnswer(invocation -> {
            Context context = new Context();
            context.setVariables(invocation.getArgument(1));
            return templateEngine.process(invocation.getArgument(0, String.class), context);
        });
    }

    private String createGuestAndRoom(int roomNumber, RoomType roomType) {
        String email = "guest-" + roomNumber + "@example.test";
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            Person guest = new Person();
            guest.setFirstname("Test");
            guest.setLastname("Guest");
            guest.setEmail(email);
            guest.setSecret("test-password");
            entityManager.persist(guest);

            Room room = new Room();
            room.setRoomNumber(roomNumber);
            room.setType(roomType);
            room.setState(RoomState.AVAILABLE);
            room.setCapacity(2);
            room.setPrice(100);
            entityManager.persist(room);
        });
        return email;
    }

    private ReservationDto book(String email, RoomType roomType, LocalDate start, LocalDate end, boolean earlyCheckIn) {
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(email, null, List.of()));
        try {
            return reservationService.createOrEditReservation(new CreateReservationDto(roomType, start, end, 1, earlyCheckIn, false, null, null));
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    @Configuration(proxyBeanMethods = false)
    @EntityScan(basePackageClasses = Room.class)
    @EnableJpaRepositories(basePackageClasses = IRoomJpa.class)
    @Import({PersonRepository.class, ReservationRepository.class, RoomRepository.class,
            ReservationService.class, ReservationConfirmationService.class, IReservationMapperImpl.class})
    static class TestConfiguration {
    }
}
