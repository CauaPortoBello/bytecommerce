package com.cauaporto.bytecommerce.model;

/** Métodos de pagamento suportados (simulação didática). */
public enum PaymentMethod {
    PIX("PIX"),
    CARTAO("Cartão de crédito"),
    BOLETO("Boleto bancário");

    private final String displayName;

    PaymentMethod(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
