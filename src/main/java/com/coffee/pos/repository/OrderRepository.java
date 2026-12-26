package com.coffee.pos.repository;

import com.coffee.pos.model.Order;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface OrderRepository extends JpaRepository<Order, Long> {
    Optional<Order> findByRequestId(String requestId);

    /** from（含）到 to（不含），null 代表不限制。 */
    @Query(
            "select o from Order o where (:from is null or o.createAt >= :from)"
                    + " and (:to is null or o.createAt < :to)")
    Page<Order> findByPeriod(LocalDateTime from, LocalDateTime to, Pageable pageable);
}
