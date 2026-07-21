package com.ecommerce.order_service.infrastructure.persistence;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SequenceGeneratorService {

  private final DatabaseSequenceRepository repository;

  @Transactional
  public synchronized long generateSequence(String seqName) {
    DatabaseSequence counter =
        repository
            .findById(seqName)
            .orElseGet(
                () -> {
                  DatabaseSequence newSeq = new DatabaseSequence(seqName, 0L);
                  return repository.save(newSeq);
                });
    counter.setSeq(counter.getSeq() + 1);
    repository.save(counter);
    return counter.getSeq();
  }
}
