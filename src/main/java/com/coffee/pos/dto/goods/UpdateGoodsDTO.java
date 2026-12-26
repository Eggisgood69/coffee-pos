package com.coffee.pos.dto.goods;

import jakarta.validation.constraints.*;
import lombok.Data;

/** PATCH 用：null 代表不更新該欄位。 */
@Data
public class UpdateGoodsDTO {
    @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank")
    @Size(max = 50)
    private String name;

    @Size(max = 200)
    private String description;

    @Min(0)
    private Integer amount;

    @Size(max = 40)
    private String goodsUnit;
}
