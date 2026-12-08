package com.kodat.complexhotelsystem.controllers;

import com.kodat.complexhotelsystem.Repository.RestaurantMenuRepository;
import com.kodat.complexhotelsystem.dtos.DailyRestaurantMenuDto;
import com.kodat.complexhotelsystem.enums.StayServiceCategory;
import com.kodat.complexhotelsystem.enums.StayServiceType;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Duration;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/restaurants")
@RequiredArgsConstructor
public class RestaurantMenuController {
    private final RestaurantMenuRepository menus;

    @GetMapping("/{restaurant}/menu")
    public ResponseEntity<DailyRestaurantMenuDto> getMenu(
            @PathVariable StayServiceType restaurant,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        if (restaurant.getCategory() != StayServiceCategory.RESTAURANT || date.getYear() < 1 || date.getYear() > 9999) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(menus.findDailyMenu(restaurant, date));
    }

    @GetMapping("/menu-images/{id}")
    public ResponseEntity<byte[]> getImage(@PathVariable String id) {
        return menus.findImage(id)
                .map(content -> ResponseEntity.ok()
                        .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePrivate())
                        .contentType(MediaType.IMAGE_JPEG)
                        .body(content))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @ExceptionHandler({MethodArgumentTypeMismatchException.class, MissingServletRequestParameterException.class})
    public ResponseEntity<Void> handleInvalidInput() {
        return ResponseEntity.badRequest().build();
    }
}
