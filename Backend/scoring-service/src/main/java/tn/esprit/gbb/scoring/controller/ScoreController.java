package tn.esprit.gbb.scoring.controller;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.gbb.scoring.entity.CreditScore;
import tn.esprit.gbb.scoring.service.ScoringService;
@RestController @RequestMapping("/api/scores")
public class ScoreController {
    private final ScoringService service;
    public ScoreController(ScoringService service) { this.service = service; }
    @GetMapping public List<CreditScore> list() { return service.list(); }
    @GetMapping("/{merchantId}") public CreditScore get(@PathVariable Long merchantId) { return service.get(merchantId); }
    @PostMapping("/{merchantId}/recompute") public CreditScore recompute(@PathVariable Long merchantId) {
        return service.recompute(merchantId);
    }
    @DeleteMapping("/{merchantId}") public ResponseEntity<Void> delete(@PathVariable Long merchantId) {
        service.delete(merchantId); return ResponseEntity.noContent().build();
    }
}
