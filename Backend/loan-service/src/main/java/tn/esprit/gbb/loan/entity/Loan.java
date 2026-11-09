package tn.esprit.gbb.loan.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
public class Loan {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long merchantId;
    private Long walletId;
    private BigDecimal requestedAmount;
    private BigDecimal approvedAmount;
    private BigDecimal fee;
    private BigDecimal totalDue;
    private BigDecimal amountRepaid;
    private BigDecimal repaymentRate;
    private Integer scoreAtRequest;
    @Enumerated(EnumType.STRING)
    private LoanStatus status;
    private LocalDateTime requestedAt;
    private LocalDateTime disbursedAt;
    private LocalDate dueDate;
    @OneToMany(mappedBy = "loan")
    private java.util.List<Repayment> repayments = new java.util.ArrayList<>();
    @OneToOne(mappedBy = "loan")
    private LoanDecision decision;
    protected Loan() { }
}
