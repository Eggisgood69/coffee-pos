package com.coffee.pos.model;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "product_ingredients")
@Data
public class ProductIngredient {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long productId;

    // 只存 id：若在鎖定庫存前就載入 Goods，之後會讀到舊的庫存
    private Long goodsId;

    private Integer amount;
}
