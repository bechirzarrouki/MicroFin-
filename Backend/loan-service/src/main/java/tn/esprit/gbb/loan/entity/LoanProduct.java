package tn.esprit.gbb.loan.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "loan_products")
public class LoanProduct {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal minAmount;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal maxAmount;

    @Column(nullable = false, precision = 5, scale = 4)
    private BigDecimal repaymentRate;

    @Column(nullable = false)
    private boolean active;

    protected LoanProduct() { }

    public LoanProduct(String code, String name, BigDecimal minAmount, BigDecimal maxAmount,
                       BigDecimal repaymentRate, boolean active) {
        update(code, name, minAmount, maxAmount, repaymentRate, active);
    }

    public void update(String code, String name, BigDecimal minAmount, BigDecimal maxAmount,
                       BigDecimal repaymentRate, boolean active) {
        this.code = code;
        this.name = name;
        this.minAmount = minAmount;
        this.maxAmount = maxAmount;
        this.repaymentRate = repaymentRate;
        this.active = active;
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public BigDecimal getMinAmount() { return minAmount; }
    public BigDecimal getMaxAmount() { return maxAmount; }
    public BigDecimal getRepaymentRate() { return repaymentRate; }
    public boolean isActive() { return active; }
}
