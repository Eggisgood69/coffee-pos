package com.coffee.pos.dto.goods;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class CreateGoodsDTO {
    @NotBlank
    @Size(max = 50)
    private String name;

    @Size(max = 200)
    private String description;

    @NotNull
    @Min(0)
    private Integer amount;

    @Size(max = 40)
    private String goodsUnit;
}
