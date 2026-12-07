package com.ledgerflow.common;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class MoneyFormatter {

    public static final int DISPLAY_SCALE = 2;
    public static final RoundingMode DISPLAY_ROUNDING = RoundingMode.HALF_UP;

    private MoneyFormatter() {
    }

    public static BigDecimal toDisplayAmount(BigDecimal amount) {
        return amount == null ? null : amount.setScale(DISPLAY_SCALE, DISPLAY_ROUNDING);
    }
}
