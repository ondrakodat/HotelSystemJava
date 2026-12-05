package com.kodat.complexhotelsystem.entities;

import com.kodat.complexhotelsystem.enums.StayServiceType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class StayServiceResource {
    @Id
    @Enumerated(EnumType.STRING)
    private StayServiceType type;
}
