package com.glowbeauty.backend.entity;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * Stores newsletter subscriber emails for promotional beauty drops.
 */
@Entity
@Table(name = "newsletter_subscribers")
public class NewsletterSubscriber {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 160)
    private String email;

    @Column(nullable = false, updatable = false)
    private Instant subscribedAt;

    @PrePersist
    protected void onCreate() {
        this.subscribedAt = Instant.now();
    }

    public NewsletterSubscriber() {
    }

    public NewsletterSubscriber(String email) {
        this.email = email;
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public Instant getSubscribedAt() {
        return subscribedAt;
    }
}
