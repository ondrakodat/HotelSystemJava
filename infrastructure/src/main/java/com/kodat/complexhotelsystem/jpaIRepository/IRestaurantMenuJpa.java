package com.kodat.complexhotelsystem.jpaIRepository;

import com.kodat.complexhotelsystem.entities.RestaurantMenu;
import com.kodat.complexhotelsystem.enums.StayServiceType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Optional;

public interface IRestaurantMenuJpa extends JpaRepository<RestaurantMenu, Long> {
    Optional<RestaurantMenu> findByRestaurantAndMenuDate(StayServiceType restaurant, LocalDate date);

    Optional<RestaurantMenu> findByRestaurantAndWeekday(StayServiceType restaurant, DayOfWeek weekday);

    boolean existsByRestaurantAndWeekday(StayServiceType restaurant, DayOfWeek weekday);
}
