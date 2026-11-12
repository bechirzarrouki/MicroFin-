package tn.esprit.gbb.loan.controller;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.gbb.loan.dto.LoanRequest;
import tn.esprit.gbb.loan.dto.LoanResponse;
import tn.esprit.gbb.loan.service.LoanApplicationService;

@RestController
@RequestMapping("/api/loans")
public class LoanController {
    private final LoanApplicationService loans;

    public LoanController(LoanApplicationService loans) {
        this.loans = loans;
    }

    @GetMapping
    public List<LoanResponse> list(@RequestParam(required = false) Long merchantId) {
        return loans.list(merchantId);
    }

    @GetMapping("/{id}")
    public LoanResponse get(@PathVariable Long id) { return loans.get(id); }

    @PostMapping
    public ResponseEntity<LoanResponse> create(@Valid @RequestBody LoanRequest request) {
        LoanResponse created = loans.create(request);
        return ResponseEntity.created(URI.create("/api/loans/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    public LoanResponse update(@PathVariable Long id, @Valid @RequestBody LoanRequest request) {
        return loans.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        loans.delete(id);
        return ResponseEntity.noContent().build();
    }
}
