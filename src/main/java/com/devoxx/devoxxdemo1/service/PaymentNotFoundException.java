package com.devoxx.devoxxdemo1.service;

public class PaymentNotFoundException extends RuntimeException {

    public PaymentNotFoundException(String reference) {
        super("Payment not found: " + reference);
    }
}
