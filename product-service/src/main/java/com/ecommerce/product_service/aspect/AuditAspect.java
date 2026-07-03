package com.ecommerce.product_service.aspect;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.stereotype.Component;

@Aspect
@Component
@Slf4j
public class AuditAspect {

    @Pointcut("execution(* com.ecommerce.product_service.service..create*(..)) || " +
              "execution(* com.ecommerce.product_service.service..update*(..)) || " +
              "execution(* com.ecommerce.product_service.service..delete*(..))")
    public void sensitiveOperations() {}

    @AfterReturning(pointcut = "sensitiveOperations()", returning = "result")
    public void auditOperation(JoinPoint joinPoint, Object result) {
        String methodName = joinPoint.getSignature().getName();
        String className = joinPoint.getTarget().getClass().getSimpleName();
        // Here we just log it. You could also save to DB, send to message queue, etc.
        log.info("🛡 AUDIT: Sensitive operation executed - Method: {}.{}()", className, methodName);
    }
}
