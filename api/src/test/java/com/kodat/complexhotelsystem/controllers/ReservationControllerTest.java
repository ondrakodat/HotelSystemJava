package com.kodat.complexhotelsystem.controllers;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kodat.complexhotelsystem.entities.Person;
import com.kodat.complexhotelsystem.entities.Reservation;
import com.kodat.complexhotelsystem.entities.Room;
import com.kodat.complexhotelsystem.enums.ReservationPayStatus;
import com.kodat.complexhotelsystem.enums.RoomState;
import com.kodat.complexhotelsystem.enums.RoomType;
import com.kodat.complexhotelsystem.services.jwt.RsaKeysGeneration;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.endpoint.OAuth2AccessTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:reservation-controller-tests",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.mail.username=test",
        "spring.mail.password=test",
        "google.oauth2.client-id=test-google-client-id",
        "google.oauth2.client-secret=test-google-client-secret",
        "hotel.stay-services.schedules.horizont.name=Restaurace Horizont",
        "hotel.stay-services.schedules.horizont.opens=17:00",
        "hotel.stay-services.schedules.horizont.closes=22:00",
        "hotel.stay-services.schedules.horizont.slot-minutes=90",
        "hotel.stay-services.schedules.horizont.capacity=1",
        "hotel.stay-services.schedules.horizont.max-guests=6",
        "hotel.stay-services.schedules.pool.name=Bazény",
        "hotel.stay-services.schedules.pool.opens=08:00",
        "hotel.stay-services.schedules.pool.closes=20:00",
        "hotel.stay-services.schedules.pool.slot-minutes=60",
        "hotel.stay-services.schedules.pool.capacity=2",
        "hotel.stay-services.schedules.pool.max-guests=6"
})
@AutoConfigureMockMvc
@Transactional
class ReservationControllerTest {
    @Autowired MockMvc mockMvc;
    @Autowired EntityManager entityManager;
    @MockitoBean RsaKeysGeneration rsaKeysGeneration;
    @MockitoBean OAuth2AuthorizedClientManager authorizedClientManager;
    @MockitoBean OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> tokenResponseClient;

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void guestCanReadOnlyOwnReservationsInDescendingOrderOfArrival() throws Exception {
        Person guest = createGuest("guest@example.test");
        Person otherGuest = createGuest("other@example.test");
        Person guestWithoutReservations = createGuest("new@example.test");
        Room room = createRoom();
        Reservation later = createReservation(guest, room, LocalDate.of(2027, 1, 10));
        later.setRoomType(RoomType.SINGLE_BED);
        Reservation earlier = createReservation(guest, room, LocalDate.of(2025, 1, 10));
        createReservation(otherGuest, room, LocalDate.of(2027, 2, 1));
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get("/api/reservation/mine").with(user(guest.getEmail())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(later.getId().intValue()))
                .andExpect(jsonPath("$[0].roomType").value("SINGLE_BED"))
                .andExpect(jsonPath("$[0].startOfReservation").value("2027-01-10"))
                .andExpect(jsonPath("$[0].paymentStatus").value("UNPAID"))
                .andExpect(jsonPath("$[1].id").value(earlier.getId().intValue()))
                .andExpect(jsonPath("$[1].roomType").value("DOUBLE_BED"));

        mockMvc.perform(get("/api/reservation/mine").with(user(guestWithoutReservations.getEmail())))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void anonymousCallerCannotReadReservations() throws Exception {
        mockMvc.perform(get("/api/reservation/mine"))
                .andExpect(status().isForbidden());
    }

    @Test
    void guestCanSaveAndReadAMultilineReservationNote() throws Exception {
        Person guest = createGuest("guest@example.test");
        createRoom();
        LocalDate arrival = LocalDate.now().plusDays(7);
        String note = "Prosíme o dětskou postýlku.\nPřijedeme kolem 18 hodin.";

        mockMvc.perform(put("/api/reservation/create").with(user(guest.getEmail())).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reservationRequest(arrival, "  " + note + "  ", null)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.note").value(note));
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get("/api/reservation/mine").with(user(guest.getEmail())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].note").value(note));
    }

    @Test
    void rejectsNotesLongerThanTheReservationNoteLimit() throws Exception {
        Person guest = createGuest("guest@example.test");
        createRoom();
        LocalDate arrival = LocalDate.now().plusDays(7);

        mockMvc.perform(put("/api/reservation/create").with(user(guest.getEmail())).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reservationRequest(arrival, "a".repeat(Reservation.NOTE_MAX_LENGTH + 1), null)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.note").value("Poznámka může mít nejvýše 500 znaků."));
    }

    @Test
    void guestCanCreateReservationWithoutANote() throws Exception {
        Person guest = createGuest("guest@example.test");
        createRoom();
        LocalDate arrival = LocalDate.now().plusDays(7);

        mockMvc.perform(put("/api/reservation/create").with(user(guest.getEmail())).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reservationRequest(arrival, null, null)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.note").doesNotExist());
    }

    @Test
    void guestCanChooseMealPackageDuringBooking() throws Exception {
        Person guest = createGuest("guest@example.test");
        createRoom();
        LocalDate arrival = LocalDate.now().plusDays(7);

        mockMvc.perform(put("/api/reservation/create").with(user(guest.getEmail())).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reservationRequest(arrival, null, true)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mealPackage").value(true));
    }

    @Test
    void guestCanAddMealPackageToOwnValidReservation() throws Exception {
        Person guest = createGuest("guest@example.test");
        Reservation reservation = createReservation(guest, createRoom(), LocalDate.now().plusDays(7));

        mockMvc.perform(get("/api/reservation/mine").with(user(guest.getEmail())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].mealPackage").value(false))
                .andExpect(jsonPath("$[0].servicesAvailable").value(true));

        mockMvc.perform(put("/api/reservation/{id}/meal-package", reservation.getId())
                        .with(user(guest.getEmail())).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mealPackage").value(true))
                .andExpect(jsonPath("$.totalPrice").value(2400.0));
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get("/api/reservation/mine").with(user(guest.getEmail())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].mealPackage").value(true));
    }

    @Test
    void guestCanCancelOwnReservationBeforeCheckIn() throws Exception {
        Person guest = createGuest("guest@example.test");
        LocalDate arrival = LocalDate.now().plusDays(7);
        Reservation reservation = createReservation(guest, createRoom(), arrival);
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get("/api/reservation/mine").with(user(guest.getEmail())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].cancellable").value(true))
                .andExpect(jsonPath("$[0].checkIn").value(startsWith(arrival + "T14:00")));

        mockMvc.perform(put("/api/reservation/{id}/cancel", reservation.getId())
                        .with(user(guest.getEmail())).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cancelledAt").isString())
                .andExpect(jsonPath("$.cancellable").value(false));
    }

    @Test
    void guestCannotCancelAnotherGuestsReservation() throws Exception {
        Person guest = createGuest("guest@example.test");
        Person otherGuest = createGuest("other@example.test");
        Reservation reservation = createReservation(otherGuest, createRoom(), LocalDate.now().plusDays(7));

        mockMvc.perform(put("/api/reservation/{id}/cancel", reservation.getId())
                        .with(user(guest.getEmail())).with(csrf()))
                .andExpect(status().isNotFound());
    }

    @Test
    void guestCannotCancelWhenTheStayHasStarted() throws Exception {
        Person guest = createGuest("guest@example.test");
        Reservation reservation = createReservation(guest, createRoom(), LocalDate.now().minusDays(1));

        mockMvc.perform(put("/api/reservation/{id}/cancel", reservation.getId())
                        .with(user(guest.getEmail())).with(csrf()))
                .andExpect(status().isConflict());
    }

    @Test
    void guestCanBookOneTableAndRetryWithoutCreatingADuplicate() throws Exception {
        Person guest = createGuest("guest@example.test");
        LocalDate arrival = LocalDate.now().plusDays(7);
        Reservation reservation = createReservation(guest, createRoom(), arrival);
        String request = stayServiceRequest("HORIZONT", arrival + "T17:00", 2);

        mockMvc.perform(get("/api/reservation/{id}/services/slots", reservation.getId())
                        .param("type", "HORIZONT").param("date", arrival.toString()).with(user(guest.getEmail())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].startsAt").value(startsWith(arrival + "T17:00")))
                .andExpect(jsonPath("$[0].availableGuests").value(2));

        String booking = mockMvc.perform(put("/api/reservation/{id}/services", reservation.getId())
                        .with(user(guest.getEmail())).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("HORIZONT"))
                .andReturn().getResponse().getContentAsString();
        mockMvc.perform(put("/api/reservation/{id}/services", reservation.getId())
                        .with(user(guest.getEmail())).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isOk())
                .andExpect(content().json(booking));

        mockMvc.perform(get("/api/reservation/{id}/services", reservation.getId()).with(user(guest.getEmail())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookings.length()").value(1));
    }

    @Test
    void cancellationOfAStayReleasesItsTable() throws Exception {
        Person guest = createGuest("guest@example.test");
        Person otherGuest = createGuest("other@example.test");
        LocalDate arrival = LocalDate.now().plusDays(7);
        Room room = createRoom();
        Reservation reservation = createReservation(guest, room, arrival);
        Reservation otherReservation = createReservation(otherGuest, room, arrival);

        mockMvc.perform(put("/api/reservation/{id}/services", reservation.getId())
                        .with(user(guest.getEmail())).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(stayServiceRequest("HORIZONT", arrival + "T17:00", 2)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/reservation/{id}/services/slots", otherReservation.getId())
                        .param("type", "HORIZONT").param("date", arrival.toString()).with(user(otherGuest.getEmail())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].startsAt").value(startsWith(arrival + "T18:30")));

        mockMvc.perform(put("/api/reservation/{id}/cancel", reservation.getId())
                        .with(user(guest.getEmail())).with(csrf()))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/reservation/{id}/services/slots", otherReservation.getId())
                        .param("type", "HORIZONT").param("date", arrival.toString()).with(user(otherGuest.getEmail())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].startsAt").value(startsWith(arrival + "T17:00")));
    }

    @Test
    void guestCannotBookServicesOutsideTheirStay() throws Exception {
        Person guest = createGuest("guest@example.test");
        LocalDate arrival = LocalDate.now().plusDays(7);
        Reservation reservation = createReservation(guest, createRoom(), arrival);

        mockMvc.perform(put("/api/reservation/{id}/services", reservation.getId())
                        .with(user(guest.getEmail())).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(stayServiceRequest("PANORAMA", arrival.minusDays(1) + "T18:00", 1)))
                .andExpect(status().isConflict());
        mockMvc.perform(get("/api/reservation/{id}/services", reservation.getId()).with(user("other@example.test")))
                .andExpect(status().isNotFound());
    }

    @Test
    void guestCanBookIndividualWellnessServicesWithinTheStay() throws Exception {
        Person guest = createGuest("guest@example.test");
        Person otherGuest = createGuest("other@example.test");
        LocalDate arrival = LocalDate.now().plusDays(7);
        LocalDate departure = arrival.plusDays(2);
        Room room = createRoom();
        Reservation reservation = createReservation(guest, room, arrival);
        Reservation otherReservation = createReservation(otherGuest, room, arrival);

        mockMvc.perform(get("/api/reservation/{id}/services", reservation.getId()).with(user(guest.getEmail())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.options.length()").value(6));
        mockMvc.perform(get("/api/reservation/{id}/services/slots", reservation.getId())
                        .param("type", "POOL").param("date", departure.toString()).with(user(guest.getEmail())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[2].endsAt").value(startsWith(departure + "T11:00")));

        mockMvc.perform(put("/api/reservation/{id}/services", reservation.getId())
                        .with(user(guest.getEmail())).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(stayServiceRequest("POOL", departure + "T08:00", 1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("POOL"));
        mockMvc.perform(get("/api/reservation/{id}/services/slots", otherReservation.getId())
                        .param("type", "POOL").param("date", departure.toString()).with(user(otherGuest.getEmail())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].availableGuests").value(1));

        mockMvc.perform(put("/api/reservation/{id}/services", reservation.getId())
                        .with(user(guest.getEmail())).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(stayServiceRequest("MASSAGE", arrival + "T16:00", 1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("MASSAGE"));
        mockMvc.perform(get("/api/reservation/{id}/services", reservation.getId()).with(user(guest.getEmail())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookings.length()").value(2));

        mockMvc.perform(put("/api/reservation/{id}/services", otherReservation.getId())
                        .with(user(otherGuest.getEmail())).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(stayServiceRequest("POOL", departure + "T08:00", 2)))
                .andExpect(status().isConflict());
    }

    private String stayServiceRequest(String type, String startsAt, int guests) {
        return mapper.createObjectNode().put("type", type).put("startsAt", startsAt).put("guests", guests).toString();
    }

    private Person createGuest(String email) {
        Person person = new Person();
        person.setFirstname("Test");
        person.setLastname("Guest");
        person.setEmail(email);
        person.setSecret("test-password");
        entityManager.persist(person);
        return person;
    }

    private String reservationRequest(LocalDate arrival, String note, Boolean mealPackage) {
        var request = mapper.createObjectNode()
                .put("roomType", RoomType.DOUBLE_BED.name())
                .put("startOfReservation", arrival.toString())
                .put("endOfReservation", arrival.plusDays(2).toString())
                .put("members", 2)
                .put("earlyCheckIn", false)
                .put("lateCheckOut", false);
        if (note != null) request.put("note", note);
        if (mealPackage != null) request.put("mealPackage", mealPackage);
        return request.toString();
    }

    private Room createRoom() {
        Room room = new Room();
        room.setRoomNumber(101);
        room.setType(RoomType.DOUBLE_BED);
        room.setState(RoomState.AVAILABLE);
        room.setCapacity(2);
        entityManager.persist(room);
        return room;
    }

    private Reservation createReservation(Person guest, Room room, LocalDate arrival) {
        Reservation reservation = new Reservation();
        reservation.setPerson(guest);
        reservation.setRoom(room);
        reservation.setStartOfReservation(arrival);
        reservation.setEndOfReservation(arrival.plusDays(2));
        reservation.setCheckIn(arrival.atTime(14, 0));
        reservation.setPlannedCheckOut(reservation.getEndOfReservation().atTime(11, 0));
        reservation.setMembers(2);
        reservation.setPayed(ReservationPayStatus.UNPAID);
        reservation.setTotalPrice(2400);
        entityManager.persist(reservation);
        return reservation;
    }
}
