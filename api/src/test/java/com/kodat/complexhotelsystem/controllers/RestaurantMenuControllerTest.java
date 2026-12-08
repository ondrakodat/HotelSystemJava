package com.kodat.complexhotelsystem.controllers;

import com.kodat.complexhotelsystem.entities.RestaurantMenu;
import com.kodat.complexhotelsystem.entities.RestaurantMenuDish;
import com.kodat.complexhotelsystem.entities.RestaurantMenuDish.Course;
import com.kodat.complexhotelsystem.enums.StayServiceType;
import com.kodat.complexhotelsystem.jpaIRepository.IRestaurantMenuImageJpa;
import com.kodat.complexhotelsystem.jpaIRepository.IRestaurantMenuJpa;
import com.kodat.complexhotelsystem.services.jwt.RsaKeysGeneration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.endpoint.OAuth2AccessTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:restaurant-menu-tests",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.mail.username=test",
        "spring.mail.password=test",
        "google.oauth2.client-id=test-google-client-id",
        "google.oauth2.client-secret=test-google-client-secret"
})
@AutoConfigureMockMvc
class RestaurantMenuControllerTest {
    @Autowired MockMvc mockMvc;
    @Autowired IRestaurantMenuJpa menus;
    @Autowired IRestaurantMenuImageJpa images;
    @MockitoBean RsaKeysGeneration rsaKeysGeneration;
    @MockitoBean OAuth2AuthorizedClientManager authorizedClientManager;
    @MockitoBean OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> tokenResponseClient;

    @Test
    void guestCanReadDifferentMenusByDateAndRestaurantAndDownloadStoredPhoto() throws Exception {
        mockMvc.perform(get("/api/restaurants/HORIZONT/menu").param("date", "2026-12-08"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.date").value("2026-12-08"))
                .andExpect(jsonPath("$.sample").value(true))
                .andExpect(jsonPath("$.dishes[0].name").value("Salát caprese"))
                .andExpect(jsonPath("$.dishes[1].imageId").value("horizont-main"));

        mockMvc.perform(get("/api/restaurants/HORIZONT/menu").param("date", "2026-12-09"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dishes[0].name").value("Hovězí carpaccio"));

        mockMvc.perform(get("/api/restaurants/PANORAMA/menu").param("date", "2026-12-08"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dishes[0].course").value("SOUP"));

        byte[] source = new ClassPathResource("restaurant-menu/horizont-main.jpg").getContentAsByteArray();
        assertThat(images.findById("horizont-main").orElseThrow().getContent()).isEqualTo(source);
        mockMvc.perform(get("/api/restaurants/menu-images/horizont-main"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andExpect(content().bytes(source));
        mockMvc.perform(get("/api/restaurants/menu-images/missing")).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void menuForSpecificDateReplacesExampleOnlyForThatDate() throws Exception {
        var image = images.getReferenceById("panorama-main");
        var dish = new RestaurantMenuDish(Course.MAIN, "Sváteční nabídka", "Brambory a zelenina", 350, image);
        menus.saveAndFlush(new RestaurantMenu(StayServiceType.PANORAMA, LocalDate.of(2026, 12, 24), List.of(dish)));
        menus.saveAndFlush(new RestaurantMenu(StayServiceType.PANORAMA, LocalDate.of(2026, 12, 25), List.of()));

        mockMvc.perform(get("/api/restaurants/PANORAMA/menu").param("date", "2026-12-24"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sample").value(false))
                .andExpect(jsonPath("$.dishes[0].name").value("Sváteční nabídka"));
        mockMvc.perform(get("/api/restaurants/PANORAMA/menu").param("date", "2026-12-25"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dishes").isEmpty());
        mockMvc.perform(get("/api/restaurants/PANORAMA/menu").param("date", "2026-12-17"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sample").value(true));
        mockMvc.perform(get("/api/restaurants/POOL/menu").param("date", "2026-12-24"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/restaurants/PANORAMA/menu").param("date", "invalid"))
                .andExpect(status().isBadRequest());
    }
}
