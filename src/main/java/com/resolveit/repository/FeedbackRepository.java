package com.resolveit.repository;

import com.resolveit.entity.Feedback;
import com.resolveit.enums.Role;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {
    Optional<Feedback> findByTicketId(Long id);
    List<Feedback> findByTicketEngineerId(Long id);
}
