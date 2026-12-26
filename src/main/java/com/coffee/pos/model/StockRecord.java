package com.coffee.pos.model;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "stock_record")
@Data
public class StockRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long goodsId;
    private Integer origAmount;
    private Integer changedAmount;
    private String reason;
}
