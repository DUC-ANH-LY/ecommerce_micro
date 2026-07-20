package com.ecommerce.inventory_service.infrastructure.lock;

import java.lang.reflect.Method;
import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.core.ParameterNameDiscoverer;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.expression.EvaluationContext;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.stereotype.Component;

@Aspect
@Component
@RequiredArgsConstructor
@Slf4j
public class DistributedLockAspect {

  private final StringRedisTemplate redisTemplate;

  private final ExpressionParser parser = new SpelExpressionParser();
  private final ParameterNameDiscoverer nameDiscoverer = new DefaultParameterNameDiscoverer();

  private static final String RELEASE_SCRIPT =
      "if redis.call('get', KEYS[1]) == ARGV[1] then " +
      "  return redis.call('del', KEYS[1]) " +
      "else " +
      "  return 0 " +
      "end";

  @Around("@annotation(distributedLock)")
  public Object lock(ProceedingJoinPoint joinPoint, DistributedLock distributedLock) throws Throwable {
    MethodSignature signature = (MethodSignature) joinPoint.getSignature();
    Method method = signature.getMethod();
    Object[] args = joinPoint.getArgs();

    // Parse keys from SpEL expression
    List<String> keys = resolveKeys(method, args, distributedLock.keyExpression());
    if (keys.isEmpty()) {
      return joinPoint.proceed();
    }

    // Sort keys to prevent distributed deadlocks
    Collections.sort(keys);

    String clientId = UUID.randomUUID().toString();
    List<String> acquiredKeys = new ArrayList<>();
    long waitTime = distributedLock.waitTime();
    long leaseTime = distributedLock.leaseTime();
    long end = System.currentTimeMillis() + waitTime;

    boolean allLocksAcquired = false;

    try {
      while (System.currentTimeMillis() < end) {
        boolean success = true;
        for (String rawKey : keys) {
          String lockKey = "lock:product:" + rawKey;
          Boolean acquired = redisTemplate.opsForValue().setIfAbsent(
              lockKey, clientId, Duration.ofMillis(leaseTime));
          
          if (Boolean.TRUE.equals(acquired)) {
            acquiredKeys.add(lockKey);
          } else {
            success = false;
            break;
          }
        }

        if (success) {
          allLocksAcquired = true;
          break;
        }

        // Release partially acquired locks and retry
        releaseLocks(acquiredKeys, clientId);
        acquiredKeys.clear();
        Thread.sleep(50); // backoff duration
      }

      if (!allLocksAcquired) {
        log.error("Failed to acquire distributed lock for keys: {} within {} ms", keys, waitTime);
        throw new RuntimeException("System is busy, please try again later.");
      }

      log.info("Successfully acquired distributed locks for keys: {}", keys);
      return joinPoint.proceed();

    } finally {
      if (allLocksAcquired || !acquiredKeys.isEmpty()) {
        releaseLocks(acquiredKeys, clientId);
        log.info("Released distributed locks for keys: {}", keys);
      }
    }
  }

  private List<String> resolveKeys(Method method, Object[] args, String expressionStr) {
    EvaluationContext context = new StandardEvaluationContext();
    String[] params = nameDiscoverer.getParameterNames(method);
    if (params != null) {
      for (int i = 0; i < params.length; i++) {
        context.setVariable(params[i], args[i]);
      }
    }

    Expression expression = parser.parseExpression(expressionStr);
    Object value = expression.getValue(context);

    if (value == null) {
      return Collections.emptyList();
    }

    if (value instanceof Collection) {
      return ((Collection<?>) value).stream()
          .filter(Objects::nonNull)
          .map(Object::toString)
          .collect(Collectors.toList());
    }

    return Collections.singletonList(value.toString());
  }

  private void releaseLocks(List<String> lockKeys, String clientId) {
    for (String lockKey : lockKeys) {
      try {
        redisTemplate.execute(
            new DefaultRedisScript<>(RELEASE_SCRIPT, Long.class),
            Collections.singletonList(lockKey),
            clientId);
      } catch (Exception e) {
        log.error("Failed to release lock for key: {}", lockKey, e);
      }
    }
  }
}
