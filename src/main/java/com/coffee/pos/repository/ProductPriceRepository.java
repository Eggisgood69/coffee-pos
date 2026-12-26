package com.coffee.pos.repository;

import com.coffee.pos.model.ProductPrice;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductPriceRepository extends JpaRepository<ProductPrice, Long> {
    Optional<ProductPrice> findFirstByProductIdOrderByIdDesc(Long productId);
}
