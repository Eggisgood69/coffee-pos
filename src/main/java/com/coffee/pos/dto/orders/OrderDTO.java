package com.coffee.pos.dto.orders;

import com.coffee.pos.model.Order;
import com.coffee.pos.model.SalesRecord;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

public record OrderDTO(Long id, BigDecimal totalPrice, Instant createAt, List<Item> items) {

    public record Item(
            String name,
            String size,
            String temperature,
            String sugarLevel,
            String iceLevel,
            BigDecimal price) {}

    public static OrderDTO of(Order order, List<SalesRecord> records) {
        return new OrderDTO(
                order.getId(),
                order.getTotalPrice(),
                order.getCreateAt().toInstant(ZoneOffset.UTC),
                records.stream()
                        .map(
                                r ->
                                        new Item(
                                                r.getProduct().getName(),
                                                r.getSize(),
                                                r.getTemperature(),
                                                r.getSugarLevel(),
                                                r.getIceLevel(),
                                                r.getTotalPrice()))
                        .toList());
    }
}
