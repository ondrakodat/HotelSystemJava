package com.kodat.complexhotelsystem.entities;

import com.kodat.complexhotelsystem.enums.StayServiceType;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(uniqueConstraints = {
        @UniqueConstraint(columnNames = {"restaurant", "menu_date"}),
        @UniqueConstraint(columnNames = {"restaurant", "weekday"})
}, check = @CheckConstraint(constraint = "(menu_date is null) <> (weekday is null)"))
@Getter
@NoArgsConstructor
public class RestaurantMenu {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StayServiceType restaurant;

    @Column(name = "menu_date")
    private LocalDate menuDate;

    @Enumerated(EnumType.STRING)
    private DayOfWeek weekday;

    @ElementCollection
    @CollectionTable(name = "restaurant_menu_dish", joinColumns = @JoinColumn(name = "menu_id"))
    @OrderColumn(name = "position")
    private List<RestaurantMenuDish> dishes = new ArrayList<>();

    public RestaurantMenu(StayServiceType restaurant, DayOfWeek weekday, List<RestaurantMenuDish> dishes) {
        this.restaurant = restaurant;
        this.weekday = weekday;
        this.dishes.addAll(dishes);
    }

    public RestaurantMenu(StayServiceType restaurant, LocalDate menuDate, List<RestaurantMenuDish> dishes) {
        this.restaurant = restaurant;
        this.menuDate = menuDate;
        this.dishes.addAll(dishes);
    }
}
