package com.kodat.complexhotelsystem.Repository;

import com.kodat.complexhotelsystem.entities.RestaurantMenu;
import com.kodat.complexhotelsystem.entities.RestaurantMenuDish;
import com.kodat.complexhotelsystem.entities.RestaurantMenuDish.Course;
import com.kodat.complexhotelsystem.entities.RestaurantMenuImage;
import com.kodat.complexhotelsystem.enums.StayServiceType;
import com.kodat.complexhotelsystem.jpaIRepository.IRestaurantMenuImageJpa;
import com.kodat.complexhotelsystem.jpaIRepository.IRestaurantMenuJpa;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "hotel.restaurant-menu.seed-samples", havingValue = "true", matchIfMissing = true)
public class RestaurantMenuInitializer implements ApplicationRunner {
    private final IRestaurantMenuJpa menus;
    private final IRestaurantMenuImageJpa images;

    @Override
    public void run(ApplicationArguments args) throws IOException {
        seedRestaurant(StayServiceType.HORIZONT);
        seedRestaurant(StayServiceType.PANORAMA);
    }

    private void seedRestaurant(StayServiceType restaurant) throws IOException {
        String slug = restaurant.name().toLowerCase(Locale.ROOT);
        var source = new ClassPathResource("restaurant-menu/" + slug + ".tsv");
        Map<Course, RestaurantMenuImage> courseImages = new EnumMap<>(Course.class);
        Map<DayOfWeek, List<RestaurantMenuDish>> weekdays = new EnumMap<>(DayOfWeek.class);

        for (String line : source.getContentAsString(StandardCharsets.UTF_8).lines().toList()) {
            String[] fields = line.split("\\t");
            DayOfWeek weekday = DayOfWeek.valueOf(fields[0]);
            Course course = Course.valueOf(fields[1]);
            if (!courseImages.containsKey(course)) {
                courseImages.put(course, seedImage(slug + "-" + course.name().toLowerCase(Locale.ROOT)));
            }
            weekdays.computeIfAbsent(weekday, key -> new ArrayList<>())
                    .add(new RestaurantMenuDish(course, fields[2], fields[3], Integer.parseInt(fields[4]),
                            courseImages.get(course)));
        }

        for (var entry : weekdays.entrySet()) {
            DayOfWeek weekday = entry.getKey();
            if (menus.existsByRestaurantAndWeekday(restaurant, weekday)) continue;

            try {
                menus.saveAndFlush(new RestaurantMenu(restaurant, weekday, entry.getValue()));
            } catch (DataIntegrityViolationException exception) {
                if (!menus.existsByRestaurantAndWeekday(restaurant, weekday)) throw exception;
            }
        }
    }

    private RestaurantMenuImage seedImage(String id) throws IOException {
        var existing = images.findById(id);
        if (existing.isPresent()) return existing.get();

        byte[] content = new ClassPathResource("restaurant-menu/" + id + ".jpg").getContentAsByteArray();
        try {
            return images.saveAndFlush(new RestaurantMenuImage(id, content));
        } catch (DataIntegrityViolationException exception) {
            return images.findById(id).orElseThrow(() -> exception);
        }
    }
}
