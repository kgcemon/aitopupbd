package com.gamebazar.topup.models.payment;


import java.io.Serializable;

public class PaymentMethod implements Serializable {
    private int id;
    private String icon;
    private String method;
    private String description;
    private String number;
    private int status;

    public PaymentMethod(int id, String icon, String method, String description, String number, int status) {
        this.id = id;
        this.icon = icon;
        this.method = method;
        this.description = description;
        this.number = number;
        this.status = status;
    }

    public int getId() { return id; }
    public String getIcon() { return icon; }
    public String getMethod() { return method; }
    public String getDescription() { return description; }
    public String getNumber() { return number; }
    public int getStatus() { return status; }
}

