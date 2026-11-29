package tn.esprit.gbb.notification.controller;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.gbb.notification.entity.*;
import tn.esprit.gbb.notification.service.NotificationService;
@RestController @RequestMapping("/api/notifications")
public class NotificationController {
    public record CreateRequest(@NotNull @Positive Long recipientId, @NotNull Notification.Type type,
        @NotBlank String title, @NotBlank String message, String sourceEventId) { }
    public record PreferenceRequest(boolean emailEnabled, boolean realtimeEnabled) { }
    private final NotificationService service;
    public NotificationController(NotificationService service) { this.service = service; }
    @GetMapping public List<Notification> list(@RequestParam(required = false) Long recipientId) {
        return service.list(recipientId);
    }
    @GetMapping("/{id}") public Notification get(@PathVariable String id) { return service.get(id); }
    @PostMapping public ResponseEntity<Notification> create(@Valid @RequestBody CreateRequest request) {
        Notification item = service.create(request.recipientId(), request.type(), request.title(),
            request.message(), request.sourceEventId());
        return ResponseEntity.created(URI.create("/api/notifications/" + item.id)).body(item);
    }
    @PatchMapping("/{id}/read") public Notification read(@PathVariable String id) { return service.read(id); }
    @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable String id) {
        service.delete(id); return ResponseEntity.noContent().build();
    }
    @GetMapping("/preferences/{userId}") public NotificationPreference preference(@PathVariable Long userId) {
        return service.preference(userId);
    }
    @PutMapping("/preferences/{userId}") public NotificationPreference preference(@PathVariable Long userId,
            @Valid @RequestBody PreferenceRequest request) {
        return service.updatePreference(userId, request.emailEnabled(), request.realtimeEnabled());
    }
}
