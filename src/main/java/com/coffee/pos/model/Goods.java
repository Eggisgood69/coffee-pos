package com.coffee.pos.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Data;
import org.hibernate.annotations.DynamicUpdate;

@Entity
@Table(name = "goods")
@Data
// 只更新有變動的欄位，修改名稱時才不會把同時結帳扣掉的庫存蓋回去
@DynamicUpdate
public class Goods {
    @Id
    @GeneratedValue(strategy = jakarta.persistence.GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String description;
    private Integer amount;
    private LocalDateTime createAt;
    private LocalDateTime updateAt;
    private String goodsUnit;
}
