package com.resolveit.repository;

import com.resolveit.entity.Notification;
import com.resolveit.enums.Role;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findTop100ByUserIdOrderByIdDesc(Long id);
    Optional<Notification> findByIdAndUserId(Long id, Long userId);
    @Modifying
    @Query("update Notification n set n.isRead = true where n.user.id = :userId and n.isRead = false")
    void markAllRead(@Param("userId") Long userId);
}
