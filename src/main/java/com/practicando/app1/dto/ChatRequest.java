package com.practicando.app1.dto;

public class ChatRequest {
    private String query;
    private String signature;

    public ChatRequest() {}
    // Getters y Setters (Obligatorios para que Spring funcione)
    public String getQuery() { return query; }
    public void setQuery(String query) { this.query = query; }
    public String getSignature() { return signature; }
    public void setSignature(String signature) { this.signature = signature; }
}