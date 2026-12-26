package com.coffee.pos.repository;

import com.coffee.pos.model.SalesRecord;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SalesRecordRepository extends JpaRepository<SalesRecord, Long> {
    List<SalesRecord> findByOrderIdInOrderById(Collection<Long> orderIds);
}
