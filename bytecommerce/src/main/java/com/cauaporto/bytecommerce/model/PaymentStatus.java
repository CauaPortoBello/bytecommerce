package com.cauaporto.bytecommerce.model;

/** Resultado do processamento de um pagamento. */
public enum PaymentStatus {
    /** Pagamento confirmado imediatamente. */
    APPROVED("Aprovado"),
    /** Pagamento gerado, aguardando compensação (ex.: boleto). */
    PENDING("Pendente"),
    /** Pagamento recusado (ex.: saldo ou limite insuficiente). */
    REFUSED("Recusado");

    private final String description;

    PaymentStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
