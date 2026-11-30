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
import com.kodat.complexhotelsystem.interfaces.Iservices.Imapper.IReservationMapperImpl;
import com.kodat.complexhotelsystem.jpaIRepository.IRoomJpa;
import com.kodat.complexhotelsystem.services.ReservationService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ContextConfiguration(classes = ReservationAvailabilityTest.TestConfiguration.class)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class ReservationAvailabilityTest {
    @Autowired EntityManager entityManager;
    @Autowired PlatformTransactionManager transactionManager;
    @Autowired ReservationService reservationService;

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
            return reservationService.createOrEditReservation(new CreateReservationDto(roomType, start, end, 1, earlyCheckIn, false));
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    @Configuration(proxyBeanMethods = false)
    @EntityScan(basePackageClasses = Room.class)
    @EnableJpaRepositories(basePackageClasses = IRoomJpa.class)
    @Import({PersonRepository.class, ReservationRepository.class, RoomRepository.class,
            ReservationService.class, IReservationMapperImpl.class})
    static class TestConfiguration {
    }
}
