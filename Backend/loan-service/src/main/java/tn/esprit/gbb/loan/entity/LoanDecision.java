package tn.esprit.gbb.loan.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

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
    public LoanDecision(Loan loan, String decidedBy, DecisionType decision, String comment) {
        this.loan = loan; this.decidedBy = decidedBy; this.decision = decision;
        this.comment = comment; this.decidedAt = LocalDateTime.now(ZoneOffset.UTC);
    }
    public Long getId() { return id; }
    public String getDecidedBy() { return decidedBy; }
    public DecisionType getDecision() { return decision; }
    public String getComment() { return comment; }
    public LocalDateTime getDecidedAt() { return decidedAt; }
}
