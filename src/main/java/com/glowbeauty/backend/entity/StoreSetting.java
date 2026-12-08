package com.glowbeauty.backend.entity;

import jakarta.persistence.*;

/**
 * Key-value store configuration persisted in the database (store banner, tagline, etc.).
 */
@Entity
@Table(name = "store_settings")
public class StoreSetting {

    @Id
    @Column(name = "setting_key", length = 80)
    private String key;

    @Column(name = "setting_value", nullable = false, length = 500)
    private String value;

    public StoreSetting() {
    }

    public StoreSetting(String key, String value) {
        this.key = key;
        this.value = value;
    }

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }
}
