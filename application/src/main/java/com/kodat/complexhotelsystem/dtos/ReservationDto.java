    package com.kodat.complexhotelsystem.dtos;

    import com.kodat.complexhotelsystem.enums.ReservationPayStatus;
    import com.kodat.complexhotelsystem.enums.RoomType;
    import lombok.AllArgsConstructor;
    import lombok.Getter;
    import lombok.NoArgsConstructor;
    import lombok.Setter;

    import java.math.BigDecimal;
    import java.time.LocalDate;
    import java.time.LocalDateTime;
    import java.util.Date;

    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    public class ReservationDto {
        private Long id;
        private Long roomId;

        private LocalDate startOfReservation;
        private LocalDate endOfReservation;

        private ReservationPayStatus paymentStatus;
        private float totalPrice;

        private int members;

        private LocalDateTime checkIn;
        private LocalDateTime plannedCheckOut;
        private LocalDateTime realCheckOut;
        private LocalDateTime cancelledAt;
        private boolean cancellable;

        private boolean earlyCheckIn;
        private boolean lateCheckOut;
        private RoomType roomType;
        private String note;
        private boolean mealPackage;
        private boolean servicesAvailable;

    }
