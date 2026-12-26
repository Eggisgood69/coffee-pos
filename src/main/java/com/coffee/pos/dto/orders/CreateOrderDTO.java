package com.coffee.pos.dto.orders;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import lombok.Data;

@Data
public class CreateOrderDTO {
    /** 用戶端為每張訂單產生一次，重送時沿用。 */
    @NotNull private UUID requestId;

    /** 店員看到的總價；與後端計算不符時拒絕訂單。 */
    @NotNull private BigDecimal expectedTotal;

    @NotEmpty
    @Size(max = 100)
    private List<@NotNull @Valid Item> items;

    @Data
    public static class Item {
        @NotBlank private String productCode;

        @Pattern(regexp = "[小中大]")
        private String size;

        @Size(max = 10)
        private String temperature;

        @Size(max = 10)
        private String sugarLevel;

        @Size(max = 10)
        private String iceLevel;
    }
}
