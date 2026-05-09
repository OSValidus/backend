package com.practicando.app1.dto;

public class PaymentRequiredResponse {
    private String resourceId;
    private double price;
    private String message;

    public PaymentRequiredResponse(String resourceId, double price, String message) {
        this.resourceId = resourceId;
        this.price = price;
        this.message = message;
    }

    // Getters
    public String getResourceId() { return resourceId; }
    public double getPrice() { return price; }
    public String getMessage() { return message; }
}