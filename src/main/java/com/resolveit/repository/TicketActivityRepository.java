package com.resolveit.repository;

import com.resolveit.entity.TicketActivity;
import com.resolveit.enums.Role;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;

public interface TicketActivityRepository extends JpaRepository<TicketActivity, Long> {
    List<TicketActivity> findByTicketIdOrderByIdAsc(Long id);
    List<TicketActivity> findTop10ByOrderByIdDesc();
}
