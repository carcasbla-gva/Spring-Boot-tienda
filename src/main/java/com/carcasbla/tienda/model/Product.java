package com.carcasbla.tienda.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "product")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(nullable = false, length = 255)
    private String photo;

    @Column(nullable = false)
    private double price;

    @Column(length = 40)
    private String category = ProductCategory.OTHER.getLabel();

    private Boolean available = true;

    public Product() {
    }

    public Product(String name, String photo, double price) {
        this.name = name;
        this.photo = photo;
        this.price = price;
    }

    public Product(String name, String photo, double price, ProductCategory category) {
        this(name, photo, price);
        this.category = category.getLabel();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPhoto() {
        return photo;
    }

    public void setPhoto(String photo) {
        this.photo = photo;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public String getCategory() {
        return category == null || category.isBlank() ? ProductCategory.OTHER.getLabel() : category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public boolean isAvailable() {
        return available == null || available;
    }

    public void setAvailable(Boolean available) {
        this.available = available;
    }

    @PrePersist
    @PreUpdate
    private void ensureCategory() {
        if (category == null || category.isBlank()) {
            category = ProductCategory.OTHER.getLabel();
        }
        if (available == null) {
            available = true;
        }
    }
}
