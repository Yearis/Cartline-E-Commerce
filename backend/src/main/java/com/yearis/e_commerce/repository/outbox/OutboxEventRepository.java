package com.yearis.e_commerce.repository.outbox;

import com.yearis.e_commerce.entity.OutboxEvent;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {

    List<OutboxEvent> findAllByOrderByIdAsc(Pageable pageable);

    // need method for batch upsert too
}
