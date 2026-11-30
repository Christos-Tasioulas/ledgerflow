package com.ledgerflow.invoice;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Getter
public enum InvoiceStatus {
    DRAFT("DRAFT"),
    ISSUED("ISSUED"),
    PARTIALLY_PAID("PARTIALLY_PAID"),
    PAID("PAID"),
    VOID("VOID");

    private final String invoiceStatus;
}
