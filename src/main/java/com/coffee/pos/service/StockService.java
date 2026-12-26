package com.coffee.pos.service;

import com.coffee.pos.config.ApiException;
import com.coffee.pos.model.Goods;
import com.coffee.pos.model.StockRecord;
import com.coffee.pos.repository.GoodsRepository;
import com.coffee.pos.repository.StockRecordRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 所有會增減庫存的操作都在這裡：先鎖定資料列再計算，並留下 stock_record。 */
@Service
public class StockService {
    @Autowired private GoodsRepository goodsRepository;
    @Autowired private StockRecordRepository stockRecordRepository;

    @Transactional
    public Goods restock(Long goodsId, int amount) {
        Goods goods =
                goodsRepository.lockAllByIdIn(List.of(goodsId)).stream()
                        .findFirst()
                        .orElseThrow(
                                () -> new ApiException(HttpStatus.NOT_FOUND, "Goods not found"));
        change(goods, amount, "restock");
        return goods;
    }

    /** needed：goods id 對應需要的數量；任何一項不足就整筆拒絕。 */
    @Transactional
    public void consume(Map<Long, Integer> needed, String reason) {
        if (needed.isEmpty()) {
            return;
        }
        for (Goods goods : goodsRepository.lockAllByIdIn(needed.keySet())) {
            int amount = needed.get(goods.getId());
            if (goods.getAmount() < amount) {
                throw new ApiException(
                        HttpStatus.CONFLICT,
                        "Not enough " + goods.getName() + " for this order. Please restock.");
            }
            change(goods, -amount, reason);
        }
    }

    private void change(Goods goods, int delta, String reason) {
        StockRecord record = new StockRecord();
        record.setGoodsId(goods.getId());
        record.setOrigAmount(goods.getAmount());
        record.setChangedAmount(delta);
        record.setReason(reason);
        stockRecordRepository.save(record);
        try {
            goods.setAmount(Math.addExact(goods.getAmount(), delta));
        } catch (ArithmeticException e) {
            throw new ApiException(HttpStatus.CONFLICT, "Stock amount is too large");
        }
        goods.setUpdateAt(LocalDateTime.now());
    }
}
