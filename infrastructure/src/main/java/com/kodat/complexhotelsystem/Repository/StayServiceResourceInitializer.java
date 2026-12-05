package com.kodat.complexhotelsystem.Repository;

import com.kodat.complexhotelsystem.entities.StayServiceResource;
import com.kodat.complexhotelsystem.enums.StayServiceType;
import com.kodat.complexhotelsystem.jpaIRepository.IStayServiceResourceJpa;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class StayServiceResourceInitializer implements ApplicationRunner {
    private final IStayServiceResourceJpa resources;

    @Override
    public void run(ApplicationArguments args) {
        for (StayServiceType type : StayServiceType.values()) {
            if (resources.existsById(type)) continue;

            try {
                resources.saveAndFlush(new StayServiceResource(type));
            } catch (DataIntegrityViolationException exception) {
                if (!resources.existsById(type)) throw exception;
            }
        }
    }
}
