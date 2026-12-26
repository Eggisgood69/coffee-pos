package com.coffee.pos.repository;

import com.coffee.pos.model.Goods;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface GoodsRepository extends JpaRepository<Goods, Long> {
    Page<Goods> findByNameContaining(String name, Pageable pageable);

    /** 鎖定要異動庫存的資料列；固定依 id 順序上鎖，避免同時結帳時互相 deadlock。 */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select g from Goods g where g.id in :ids order by g.id")
    List<Goods> lockAllByIdIn(Collection<Long> ids);
}
