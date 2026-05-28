package com.gamebazar.topup.models.item;

import java.io.Serializable;

public class ProductItem implements Serializable {
    public int id;
    public String name;
    public double price;
    public String denom;

    public ProductItem(int id, String name, double price, String denom) {
        this.id = id;
        this.name = name;
        this.price = price;
        this.denom = denom;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public String getDenom() {
        return denom;
    }

    public void setDenom(String denom) {
        this.denom = denom;
    }
}
