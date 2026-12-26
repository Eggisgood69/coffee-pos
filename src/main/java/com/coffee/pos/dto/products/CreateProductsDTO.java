package com.coffee.pos.dto.products;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class CreateProductsDTO {
    @NotBlank
    @Size(max = 50)
    private String name;

    @Size(max = 200)
    private String description;
}
