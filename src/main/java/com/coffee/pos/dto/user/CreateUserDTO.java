package com.coffee.pos.dto.user;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class CreateUserDTO {
    @NotBlank
    @Size(max = 50)
    String userName;

    @NotBlank
    @Email
    @Size(max = 100)
    String email;
}
