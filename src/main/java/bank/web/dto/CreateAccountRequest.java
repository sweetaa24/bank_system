package bank.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;

public record CreateAccountRequest(
        @NotBlank(message = "Owner name must not be blank")
        String owner,

        @PositiveOrZero(message = "Initial balance must not be negative")
        double initialBalance
) {
}