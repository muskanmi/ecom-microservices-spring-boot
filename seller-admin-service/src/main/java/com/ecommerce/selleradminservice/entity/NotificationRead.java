package com.ecommerce.selleradminservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** A single notification the seller has opened or dismissed. */
@Entity
@Table(
        name = "seller_notification_read",
        uniqueConstraints = @UniqueConstraint(columnNames = {"seller_id", "notif_key"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class NotificationRead {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "seller_id", nullable = false)
    private Long sellerId;

    @Column(name = "notif_key", nullable = false, length = 100)
    private String key;

    public NotificationRead(Long sellerId, String key) {
        this.sellerId = sellerId;
        this.key = key;
    }
}
