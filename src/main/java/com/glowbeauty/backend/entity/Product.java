package com.glowbeauty.backend.entity;

import jakarta.persistence.*;

/**
 * Represents a beauty, makeup, skincare, haircare, or fragrance product.
 */
@Entity
@Table(name = "products")
public class Product {

    @Id
    @Column(length = 40)
    private String id;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, length = 120)
    private String brand;

    @Column(nullable = false, length = 60)
    private String category;

    @Column(nullable = false)
    private Integer price;

    @Column(nullable = false)
    private Integer originalPrice;

    @Column(length = 40)
    private String discount;

    @Column(nullable = false)
    private Double rating;

    @Column(nullable = false)
    private Integer reviewsCount;

    @Column(length = 50)
    private String tag;

    @Column(nullable = false, length = 500)
    private String image;

    @Column(nullable = false, length = 1000)
    private String description;

    @Column(nullable = false)
    private Integer stockQuantity = 50;

    public Product() {
    }

    public Product(String id, String name, String brand, String category, Integer price, Integer originalPrice,
                   String discount, Double rating, Integer reviewsCount, String tag, String image,
                   String description, Integer stockQuantity) {
        this.id = id;
        this.name = name;
        this.brand = brand;
        this.category = category;
        this.price = price;
        this.originalPrice = originalPrice;
        this.discount = discount;
        this.rating = rating;
        this.reviewsCount = reviewsCount;
        this.tag = tag;
        this.image = image;
        this.description = description;
        this.stockQuantity = stockQuantity;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public Integer getPrice() {
        return price;
    }

    public void setPrice(Integer price) {
        this.price = price;
    }

    public Integer getOriginalPrice() {
        return originalPrice;
    }

    public void setOriginalPrice(Integer originalPrice) {
        this.originalPrice = originalPrice;
    }

    public String getDiscount() {
        return discount;
    }

    public void setDiscount(String discount) {
        this.discount = discount;
    }

    public Double getRating() {
        return rating;
    }

    public void setRating(Double rating) {
        this.rating = rating;
    }

    public Integer getReviewsCount() {
        return reviewsCount;
    }

    public void setReviewsCount(Integer reviewsCount) {
        this.reviewsCount = reviewsCount;
    }

    public String getTag() {
        return tag;
    }

    public void setTag(String tag) {
        this.tag = tag;
    }

    public String getImage() {
        return image;
    }

    public void setImage(String image) {
        this.image = image;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getStockQuantity() {
        return stockQuantity;
    }

    public void setStockQuantity(Integer stockQuantity) {
        this.stockQuantity = stockQuantity;
    }
}
