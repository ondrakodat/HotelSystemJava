package com.kodat.complexhotelsystem.Repository;

import com.kodat.complexhotelsystem.dtos.DailyRestaurantMenuDto;
import com.kodat.complexhotelsystem.entities.RestaurantMenuImage;
import com.kodat.complexhotelsystem.enums.StayServiceType;
import com.kodat.complexhotelsystem.jpaIRepository.IRestaurantMenuImageJpa;
import com.kodat.complexhotelsystem.jpaIRepository.IRestaurantMenuJpa;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class RestaurantMenuRepository {
    private final IRestaurantMenuJpa menus;
    private final IRestaurantMenuImageJpa images;

    @Transactional(readOnly = true)
    public DailyRestaurantMenuDto findDailyMenu(StayServiceType restaurant, LocalDate date) {
        return menus.findByRestaurantAndMenuDate(restaurant, date)
                .or(() -> menus.findByRestaurantAndWeekday(restaurant, date.getDayOfWeek()))
                .map(menu -> new DailyRestaurantMenuDto(date, menu.getWeekday() != null,
                        menu.getDishes().stream()
                                .map(dish -> new DailyRestaurantMenuDto.Dish(dish.getCourse(), dish.getName(),
                                        dish.getDescription(), dish.getPriceCzk(), dish.getImage().getId()))
                                .toList()))
                .orElseGet(() -> new DailyRestaurantMenuDto(date, false, List.of()));
    }

    public Optional<byte[]> findImage(String id) {
        return images.findById(id).map(RestaurantMenuImage::getContent);
    }
}
