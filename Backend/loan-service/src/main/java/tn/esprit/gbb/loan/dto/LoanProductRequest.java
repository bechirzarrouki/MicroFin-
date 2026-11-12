package tn.esprit.gbb.loan.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record LoanProductRequest(
    @NotBlank @Size(max = 40) String code,
    @NotBlank @Size(max = 120) String name,
    @NotNull @DecimalMin("0.01") @Digits(integer = 17, fraction = 2) BigDecimal minAmount,
    @NotNull @DecimalMin("0.01") @Digits(integer = 17, fraction = 2) BigDecimal maxAmount,
    @NotNull @DecimalMin("0.0001") @DecimalMax("1.0") @Digits(integer = 1, fraction = 4) BigDecimal repaymentRate,
    @NotNull Boolean active
) { }
