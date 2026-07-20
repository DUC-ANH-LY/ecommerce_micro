package com.ecommerce.inventory_service.infrastructure.lock;

import com.ecommerce.inventory_service.application.command.interfaces.CommandHandler;
import java.time.Duration;
import java.util.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

@Slf4j
public class DistributedLockCommandHandlerDecorator<C, R> implements CommandHandler<C, R> {

  private final CommandHandler<C, R> delegate;
  private final StringRedisTemplate redisTemplate;
  private final LockKeyResolver<C> keyResolver;
  private final long leaseTime;
  private final long waitTime;

  private static final String RELEASE_SCRIPT =
      "if redis.call('get', KEYS[1]) == ARGV[1] then " +
      "  return redis.call('del', KEYS[1]) " +
      "else " +
      "  return 0 " +
      "end";

  public interface LockKeyResolver<C> {
    List<String> resolveKeys(C command);
  }

  public DistributedLockCommandHandlerDecorator(
      CommandHandler<C, R> delegate,
      StringRedisTemplate redisTemplate,
      LockKeyResolver<C> keyResolver,
      long leaseTime,
      long waitTime) {
    this.delegate = delegate;
    this.redisTemplate = redisTemplate;
    this.keyResolver = keyResolver;
    this.leaseTime = leaseTime;
    this.waitTime = waitTime;
  }

  @Override
  public R handle(C command) {
    List<String> keys = keyResolver.resolveKeys(command);
    if (keys.isEmpty()) {
      return delegate.handle(command);
    }

    // Sort keys to prevent distributed deadlocks
    List<String> sortedKeys = new ArrayList<>(keys);
    Collections.sort(sortedKeys);

    String clientId = UUID.randomUUID().toString();
    List<String> acquiredKeys = new ArrayList<>();
    long end = System.currentTimeMillis() + waitTime;
    boolean allLocksAcquired = false;

    try {
      while (System.currentTimeMillis() < end) {
        boolean success = true;
        for (String rawKey : sortedKeys) {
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
      return delegate.handle(command);

    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new RuntimeException("Lock acquisition interrupted", e);
    } finally {
      if (allLocksAcquired || !acquiredKeys.isEmpty()) {
        releaseLocks(acquiredKeys, clientId);
        log.info("Released distributed locks for keys: {}", keys);
      }
    }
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
