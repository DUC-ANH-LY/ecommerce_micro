package com.ecommerce.inventory_service.infrastructure.lock;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface DistributedLock {
  /**
   * SpEL expression to define lock keys. Example: "#command.items().![productId]"
   */
  String keyExpression();

  /**
   * Lock lease time in milliseconds (auto-releases after this duration to prevent deadlocks).
   */
  long leaseTime() default 5000;

  /**
   * Maximum wait time in milliseconds to acquire the lock before giving up.
   */
  long waitTime() default 2000;
}
