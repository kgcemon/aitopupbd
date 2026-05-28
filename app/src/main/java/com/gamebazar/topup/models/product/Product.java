package com.gamebazar.topup.models.product;

public class Product {
    private int id;
    private String name;
    private String image;
    private String slug;

    public Product(int id, String name, String image, String slug) {
        this.id = id;
        this.name = name;
        this.image = image;
        this.slug = slug;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getImage() { return image; }
    public String getSlug() { return slug; }
}
