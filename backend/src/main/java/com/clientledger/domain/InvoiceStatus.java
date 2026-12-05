package com.clientledger.domain;

public enum InvoiceStatus {
    DRAFT,
    SENT,
    PAID;

    public boolean canTransitionTo(InvoiceStatus target) {
        return switch (this) {
            case DRAFT -> target == SENT;
            case SENT -> target == PAID;
            case PAID -> false;
        };
    }
}
