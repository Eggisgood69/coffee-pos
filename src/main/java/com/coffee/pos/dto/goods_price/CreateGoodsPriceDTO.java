package com.coffee.pos.dto.goods_price;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import lombok.Data;

@Data
public class CreateGoodsPriceDTO {
    @NotNull Long goods_id;

    @NotNull
    @DecimalMin("0")
    @Digits(integer = 8, fraction = 2)
    BigDecimal price;
}
