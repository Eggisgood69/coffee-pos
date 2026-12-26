package com.coffee.pos.dto.goods;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class RestockDTO {
    @NotNull
    @Min(1)
    @Max(1_000_000)
    private Integer amount;
}
