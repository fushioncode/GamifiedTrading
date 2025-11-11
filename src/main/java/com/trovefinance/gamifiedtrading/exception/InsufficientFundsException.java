package com.trovefinance.gamifiedtrading.exception;

public class InsufficientFundsException extends BadRequestException {
    public InsufficientFundsException(String message) { super(message); }
}
