package com.novarig.economy;

public final class InsufficientFundsException extends RuntimeException {
    public InsufficientFundsException(Currency currency, String message) {
        super(currency.displayName() + ": " + message);
    }
}
