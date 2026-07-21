package com.ecommerce.product_service.infrastructure.aspect;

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

  @Pointcut(
      "execution(* com.ecommerce.product_service.application.command..create*(..)) || "
          + "execution(* com.ecommerce.product_service.application.command..update*(..)) || "
          + "execution(* com.ecommerce.product_service.application.command..delete*(..)) || "
          + "execution(* com.ecommerce.product_service.application.command.interfaces.CommandHandler.handle(..))")
  public void sensitiveOperations() {}

  @AfterReturning(pointcut = "sensitiveOperations()", returning = "result")
  public void auditOperation(JoinPoint joinPoint, Object result) {
    String methodName = joinPoint.getSignature().getName();
    String className = joinPoint.getTarget().getClass().getSimpleName();
    log.info("🛡 AUDIT: Sensitive operation executed - Method: {}.{}()", className, methodName);
  }
}
