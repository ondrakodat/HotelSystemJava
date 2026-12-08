package com.kodat.complexhotelsystem.dtos;

import com.kodat.complexhotelsystem.entities.RestaurantMenuDish.Course;

import java.time.LocalDate;
import java.util.List;

public record DailyRestaurantMenuDto(LocalDate date, boolean sample, List<Dish> dishes) {
    public record Dish(Course course, String name, String description, int priceCzk, String imageId) {}
}
