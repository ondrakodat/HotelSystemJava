package com.kodat.complexhotelsystem.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class RestaurantMenuImage {
    @Id
    @Column(length = 80)
    private String id;

    @Column(nullable = false, length = 5 * 1024 * 1024)
    private byte[] content;
}
