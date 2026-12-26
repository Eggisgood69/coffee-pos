package com.coffee.pos.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import lombok.Data;

@Entity
@Table(name = "sales_record")
@Data
public class SalesRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "product_id")
    private Products product;

    private Long productPriceId;
    private Long orderId;
    private Integer amount;
    private BigDecimal totalPrice;
    private String size;
    private String temperature;
    private String sugarLevel;
    private String iceLevel;
}
