package com.kodat.complexhotelsystem.jpaIRepository;

import com.kodat.complexhotelsystem.entities.StayServiceResource;
import com.kodat.complexhotelsystem.enums.StayServiceType;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;

public interface IStayServiceResourceJpa extends JpaRepository<StayServiceResource, StayServiceType> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<StayServiceResource> findByType(StayServiceType type);
}
