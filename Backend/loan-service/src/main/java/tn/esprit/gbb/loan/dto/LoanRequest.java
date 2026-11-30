package tn.esprit.gbb.loan.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.LocalDate;

public record LoanRequest(
    @NotNull @Positive Long merchantId,
    @NotNull @Positive Long walletId,
    @NotNull @Positive Long productId,
    @NotNull @DecimalMin("0.01") @Digits(integer = 17, fraction = 2) BigDecimal requestedAmount,
    @Future LocalDate dueDate
) { }
