package com.resolveit;

import com.resolveit.enums.*;
import com.resolveit.service.TicketService;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TicketRulesTest {
    @Test
    void deadlinesUseElapsedHoursFromCreation() {
        Instant created = Instant.parse("2026-12-07T12:00:00Z");
        assertEquals(created.plus(4,ChronoUnit.HOURS), TicketService.deadline(created, Priority.CRITICAL));
        assertEquals(created.plus(8,ChronoUnit.HOURS), TicketService.deadline(created, Priority.HIGH));
        assertEquals(created.plus(24,ChronoUnit.HOURS), TicketService.deadline(created, Priority.MEDIUM));
        assertEquals(created.plus(48,ChronoUnit.HOURS), TicketService.deadline(created, Priority.LOW));
    }

    @Test
    void engineerCannotSkipAssignmentOrResolveFromHold() {
        assertTrue(TicketService.canEngineerMove(Status.ASSIGNED,Status.IN_PROGRESS));
        assertTrue(TicketService.canEngineerMove(Status.IN_PROGRESS,Status.RESOLVED));
        assertTrue(TicketService.canEngineerMove(Status.REOPENED,Status.IN_PROGRESS));
        assertFalse(TicketService.canEngineerMove(Status.OPEN,Status.IN_PROGRESS));
        assertFalse(TicketService.canEngineerMove(Status.ON_HOLD,Status.RESOLVED));
        assertFalse(TicketService.canEngineerMove(Status.RESOLVED,Status.CLOSED));
    }
}
