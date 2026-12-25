package com.demo.wellness_center.aspect;


import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Aspect
@Component
@Order(Ordered.LOWEST_PRECEDENCE - 200)
@Slf4j
public class PerformanceLoggingAspect {

    @Value("${app.performance.slow-ms:500}")
    private long slowMs;

//    @Around("execution(public * com.example.wellnesscenter.service.*Service.*(..))")
    @Around("within(@org.springframework.stereotype.Service *) && execution(public * *(..))")
    public Object time(ProceedingJoinPoint pjp) throws Throwable {
        String name = pjp.getSignature().getDeclaringType().getSimpleName() + "." + pjp.getSignature().getName();
        long start = System.nanoTime();
        try {
            Object result = pjp.proceed();
            long ms = (System.nanoTime() - start) / 1_000_000;
            if (ms >= slowMs) {
                log.warn("SLOW {} took {} ms [traceId={}]", name, ms, MDC.get("traceId"));
            } else {
                log.debug("{} OK {} ms", name, ms);
            }
            return result;
        } catch (Throwable t) {
            long ms = (System.nanoTime() - start) / 1_000_000;
            String detail = t.getClass().getName().startsWith("com.example.wellnesscenter")
                    ? t.getClass().getSimpleName() + ": " + t.getMessage()
                    : t.getClass().getSimpleName();
            log.warn("{} FAILED after {} ms: {} [traceId={}]", name, ms, detail, MDC.get("traceId"));
            throw t;
        }
    }

}