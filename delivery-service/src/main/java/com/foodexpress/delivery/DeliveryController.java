package com.foodexpress.delivery;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/deliveries")
@PreAuthorize("hasAnyRole('DELIVERY','ADMIN')")
public class DeliveryController {
  private final DeliveryService service;

  public DeliveryController(DeliveryService service) { this.service = service; }

  public record CreateRequest(@NotNull Long orderId, @NotBlank String deliveryAddress) {}
  public record StatusRequest(@NotNull DeliveryStatus status) {}

  @PostMapping
  @PreAuthorize("hasRole('ADMIN')")
  @ResponseStatus(HttpStatus.CREATED)
  public Delivery create(@Valid @RequestBody CreateRequest r) { return service.create(r.orderId(), r.deliveryAddress()); }

  @GetMapping
  @PreAuthorize("hasRole('ADMIN')")
  public List<Delivery> all() { return service.all(); }

  @GetMapping("/available")
  public List<Delivery> available() { return service.available(); }

  @GetMapping("/mine")
  public List<Delivery> mine(JwtAuthenticationToken auth) { return service.mine(auth); }

  @GetMapping("/{id}")
  public Delivery get(@PathVariable Long id) { return service.get(id); }

  @PatchMapping("/{id}/assign")
  public Delivery assign(@PathVariable Long id, @RequestParam(required = false) String courierSubject, JwtAuthenticationToken auth) {
    return service.assign(id, courierSubject, auth);
  }

  @PatchMapping("/{id}/status")
  public Delivery status(@PathVariable Long id, @Valid @RequestBody StatusRequest r, JwtAuthenticationToken auth) {
    return service.updateStatus(id, r.status(), auth);
  }

  @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
  public ResponseEntity<String> conflict() { return ResponseEntity.status(HttpStatus.CONFLICT).body("Livraison modifiee par un autre utilisateur"); }
}
