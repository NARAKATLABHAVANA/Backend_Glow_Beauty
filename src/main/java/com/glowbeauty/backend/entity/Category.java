package com.glowbeauty.backend.entity;

import jakarta.persistence.*;

/**
 * Beauty product category managed in the database and Admin Dashboard.
 */
@Entity
@Table(name = "categories")
public class Category {

    @Id
    @Column(length = 60)
    private String slug;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 20)
    private String icon;

    @Column(length = 250)
    private String description;

    @Column(nullable = false)
    private boolean active = true;

    @Column(nullable = false)
    private int displayOrder = 0;

    public Category() {
    }

    public Category(String slug, String name, String icon, String description, boolean active, int displayOrder) {
        this.slug = slug;
        this.name = name;
        this.icon = icon;
        this.description = description;
        this.active = active;
        this.displayOrder = displayOrder;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public int getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(int displayOrder) {
        this.displayOrder = displayOrder;
    }
}
