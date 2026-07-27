package br.com.loghub.api.enums;

public enum PaymentMethod {
    CASH("Cash"),
    CREDIT_CARD("Credit Card"),
    DEBIT_CARD("Debit Card"),
    PIX("PIX");
    private final String description;
    PaymentMethod(String description) {
        this.description = description;
    }
    public String getDescription() {
        return description;
    }
}
