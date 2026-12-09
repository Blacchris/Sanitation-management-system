package com.sanitation.management.notification.repository;

import com.sanitation.management.notification.entity.Notification;
import org.jspecify.annotations.NullMarked;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@NullMarked
@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {
}
