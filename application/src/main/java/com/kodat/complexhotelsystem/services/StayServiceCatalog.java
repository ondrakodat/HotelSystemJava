package com.kodat.complexhotelsystem.services;

import com.kodat.complexhotelsystem.enums.StayServiceType;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalTime;
import java.util.EnumMap;
import java.util.Map;

@Component
@Getter
@Setter
@ConfigurationProperties("hotel.stay-services")
public class StayServiceCatalog {
    private Map<StayServiceType, Schedule> schedules = new EnumMap<>(Map.of(
            StayServiceType.HORIZONT, new Schedule("Restaurace Horizont", LocalTime.of(17, 0), LocalTime.of(22, 0), 90, 8, 6),
            StayServiceType.PANORAMA, new Schedule("Restaurace Panorama", LocalTime.of(18, 0), LocalTime.of(22, 0), 90, 6, 6),
            StayServiceType.POOL, new Schedule("Bazény", LocalTime.of(8, 0), LocalTime.of(20, 0), 60, 16, 6),
            StayServiceType.SAUNA, new Schedule("Sauny", LocalTime.of(10, 0), LocalTime.of(20, 0), 60, 8, 6),
            StayServiceType.MASSAGE, new Schedule("Masáže", LocalTime.of(10, 0), LocalTime.of(19, 0), 60, 2, 1),
            StayServiceType.FITNESS, new Schedule("Fitness", LocalTime.of(8, 0), LocalTime.of(20, 0), 60, 8, 6)
    ));

    public record Schedule(String name, LocalTime opens, LocalTime closes, int slotMinutes, int capacity, int maxGuests) {
        public Schedule {
            if (name == null || name.isBlank() || opens == null || closes == null || slotMinutes <= 0
                    || Duration.between(opens, closes).toMinutes() < slotMinutes || capacity < 0 || maxGuests < 1) {
                throw new IllegalArgumentException("Invalid stay service schedule");
            }
        }
    }
}
