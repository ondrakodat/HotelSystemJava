package com.kodat.complexhotelsystem.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum StayServiceType {
    HORIZONT(StayServiceCategory.RESTAURANT),
    PANORAMA(StayServiceCategory.RESTAURANT),
    POOL(StayServiceCategory.WELLNESS),
    SAUNA(StayServiceCategory.WELLNESS),
    MASSAGE(StayServiceCategory.WELLNESS),
    FITNESS(StayServiceCategory.WELLNESS);

    private final StayServiceCategory category;
}
