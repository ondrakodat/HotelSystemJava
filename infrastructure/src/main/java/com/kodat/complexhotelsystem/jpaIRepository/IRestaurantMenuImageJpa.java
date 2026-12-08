package com.kodat.complexhotelsystem.jpaIRepository;

import com.kodat.complexhotelsystem.entities.RestaurantMenuImage;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IRestaurantMenuImageJpa extends JpaRepository<RestaurantMenuImage, String> {}
