package com.resolveit.aspect;

import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.*;
import org.slf4j.*;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class TicketLogging {
    private static final Logger LOG = LoggerFactory.getLogger(TicketLogging.class);

    @Pointcut("execution(* com.resolveit.service.TicketService.create(..)) || " +
              "execution(* com.resolveit.service.TicketService.assign(..)) || " +
              "execution(* com.resolveit.service.TicketService.move(..)) || " +
              "execution(* com.resolveit.service.TicketService.closeOrReopen(..))")
    public void workflow() {}

    @Before("workflow()")
    public void started(JoinPoint point) { LOG.debug("Ticket operation {} started", point.getSignature().getName()); }

    @AfterReturning("workflow()")
    public void completed(JoinPoint point) { LOG.info("Ticket operation {} completed", point.getSignature().getName()); }

    @AfterThrowing(pointcut="workflow()", throwing="failure")
    public void failed(JoinPoint point, Throwable failure) {
        LOG.info("Ticket operation {} rejected ({})", point.getSignature().getName(), failure.getClass().getSimpleName());
    }
}
