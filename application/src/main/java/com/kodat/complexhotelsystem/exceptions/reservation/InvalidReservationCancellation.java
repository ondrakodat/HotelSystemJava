package com.kodat.complexhotelsystem.exceptions.reservation;

public class InvalidReservationCancellation extends RuntimeException {
    public InvalidReservationCancellation(String message) {
        super(message);
    }
}
