package com.glowbeauty.backend.entity;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * Audit trail entry tracking every status change on a CustomerOrder.
 */
@Entity
@Table(name = "order_status_history")
public class OrderStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private CustomerOrder order;

    @Column(nullable = false, length = 30)
    private String status;

    @Column(length = 300)
    private String note;

    @Column(length = 120)
    private String changedBy;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
    }

    public OrderStatusHistory() {
    }

    public OrderStatusHistory(CustomerOrder order, String status, String note, String changedBy) {
        this.order = order;
        this.status = status;
        this.note = note;
        this.changedBy = changedBy;
    }

    public Long getId() {
        return id;
    }

    public CustomerOrder getOrder() {
        return order;
    }

    public void setOrder(CustomerOrder order) {
        this.order = order;
    }

    public String getStatus() {
        return status;
    }

    public String getNote() {
        return note;
    }

    public String getChangedBy() {
        return changedBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
