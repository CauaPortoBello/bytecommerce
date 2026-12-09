package com.cauaporto.bytecommerce.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Utilitário para trabalhar com valores monetários em {@link BigDecimal} com duas casas decimais. */
public final class Money {

    public static final int SCALE = 2;
    public static final BigDecimal ZERO = BigDecimal.ZERO.setScale(SCALE, RoundingMode.HALF_UP);

    private Money() {
    }

    /** Arredonda para duas casas decimais (HALF_UP). */
    public static BigDecimal round(BigDecimal value) {
        return value.setScale(SCALE, RoundingMode.HALF_UP);
    }

    /** Converte um texto numérico (ex.: "199.90") em valor monetário. */
    public static BigDecimal of(String value) {
        return round(new BigDecimal(value));
    }
}
