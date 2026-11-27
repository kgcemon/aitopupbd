package com.gamebazar.topup.models.item;

import java.io.Serializable;

public class ProductItem implements Serializable {
    public int id;
    public String name;
    public double price;
    public String denom;
    /** Sold-out package: shown greyed with "OUT OF STOCK", as on the website. */
    public boolean outOfStock;

    public ProductItem(int id, String name, double price, String denom) {
        this(id, name, price, denom, false);
    }

    public ProductItem(int id, String name, double price, String denom, boolean outOfStock) {
        this.id = id;
        this.name = name;
        this.price = price;
        this.denom = denom;
        this.outOfStock = outOfStock;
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
