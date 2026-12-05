package com.kodat.complexhotelsystem.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum StayServiceType {
    HORIZONT(StayServiceCategory.RESTAURANT),
    PANORAMA(StayServiceCategory.RESTAURANT);

    private final StayServiceCategory category;
}
