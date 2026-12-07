package com.resolveit.repository;

import com.resolveit.entity.TicketComment;
import com.resolveit.enums.Role;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;

public interface TicketCommentRepository extends JpaRepository<TicketComment, Long> {
    List<TicketComment> findByTicketIdOrderByIdAsc(Long id);
}
