package tn.esprit.gbb.loan.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
public class LoanDecision {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String decidedBy;
    @Enumerated(EnumType.STRING)
    private DecisionType decision;
    private String comment;
    private LocalDateTime decidedAt;
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "loan_id", unique = true)
    private Loan loan;
    protected LoanDecision() { }
}
