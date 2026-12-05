package com.kodat.complexhotelsystem.exceptions.reservation;

public class InvalidStayServiceRequest extends RuntimeException {
    public InvalidStayServiceRequest(String message) {
        super(message);
    }
}
