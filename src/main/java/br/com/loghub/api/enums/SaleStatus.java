package br.com.loghub.api.enums;

public enum SaleStatus {
    PENDING("Pending"),
    CONFIRMED("Confirmed"),
    CANCELLED("Cancelled"),
    COMPLETED("Completed");
    private final String description;
    SaleStatus(String description) {
        this.description = description;
    }
    public String getDescription() {
        return description;
    }
}
