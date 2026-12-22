package com.ecommerce.selleradminservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * One row per seller. Everything that happened at or before {@code readBefore}
 * counts as read, so a brand-new seller (or one who clicked "Mark all read")
 * is not shown their whole history as unread.
 */
@Entity
@Table(name = "seller_notification_state")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class NotificationReadState {

    @Id
    @Column(name = "seller_id")
    private Long sellerId;

    @Column(name = "read_before", nullable = false)
    private LocalDateTime readBefore;
}
