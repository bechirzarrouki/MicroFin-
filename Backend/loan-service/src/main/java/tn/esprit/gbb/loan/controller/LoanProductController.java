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
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.gbb.loan.dto.LoanProductRequest;
import tn.esprit.gbb.loan.dto.LoanProductResponse;
import tn.esprit.gbb.loan.service.LoanProductService;

@RestController
@RequestMapping("/api/loans/products")
public class LoanProductController {
    private final LoanProductService products;

    public LoanProductController(LoanProductService products) {
        this.products = products;
    }

    @GetMapping
    public List<LoanProductResponse> list() { return products.list(); }

    @GetMapping("/{id}")
    public LoanProductResponse get(@PathVariable Long id) { return products.get(id); }

    @PostMapping
    public ResponseEntity<LoanProductResponse> create(@Valid @RequestBody LoanProductRequest request) {
        LoanProductResponse created = products.create(request);
        return ResponseEntity.created(URI.create("/api/loans/products/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    public LoanProductResponse update(@PathVariable Long id, @Valid @RequestBody LoanProductRequest request) {
        return products.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        products.delete(id);
        return ResponseEntity.noContent().build();
    }
}
