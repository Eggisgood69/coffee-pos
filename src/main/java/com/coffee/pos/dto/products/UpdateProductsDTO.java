package com.coffee.pos.dto.products;

import jakarta.validation.constraints.*;
import lombok.Data;

/** PATCH 用：null 代表不更新該欄位。 */
@Data
public class UpdateProductsDTO {
    @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank")
    @Size(max = 50)
    private String name;

    @Size(max = 200)
    private String description;
}
