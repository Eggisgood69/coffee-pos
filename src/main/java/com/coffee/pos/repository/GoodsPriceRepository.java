package com.coffee.pos.repository;

import com.coffee.pos.model.GoodsPrice;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GoodsPriceRepository extends JpaRepository<GoodsPrice, Long> {
    Page<GoodsPrice> findByGoodsId(Long goodsId, Pageable pageable);
}
