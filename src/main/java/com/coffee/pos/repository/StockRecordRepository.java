package com.coffee.pos.repository;

import com.coffee.pos.model.StockRecord;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StockRecordRepository extends JpaRepository<StockRecord, Long> {}
