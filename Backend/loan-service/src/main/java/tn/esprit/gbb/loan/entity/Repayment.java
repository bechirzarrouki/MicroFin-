package tn.esprit.gbb.loan.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
public class Repayment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(precision = 19, scale = 2)
    private BigDecimal amount;
    private String sourceTransactionRef;
    @Column(unique = true)
    private String idempotencyKey;
    @Enumerated(EnumType.STRING)
    private RepaymentStatus status;
    private LocalDateTime createdAt;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "loan_id")
    private Loan loan;
    protected Repayment() { }
}
