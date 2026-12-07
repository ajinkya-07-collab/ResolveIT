package com.resolveit.repository;

import com.resolveit.entity.Ticket;
import com.resolveit.enums.Status;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;

public interface TicketRepository extends JpaRepository<Ticket, Long>, JpaSpecificationExecutor<Ticket> {


    interface Workload {
        Long getEngineerId();
        long getTotal();
    }

    @Query("select t.engineer.id as engineerId, count(t) as total from Ticket t " +
           "where t.engineer is not null and t.status not in :finished group by t.engineer.id")
    List<Workload> activeWorkloads(@Param("finished") Collection<Status> finished);

    List<Ticket> findByEmployeeId(Long id);
    List<Ticket> findByEngineerId(Long id);
}
