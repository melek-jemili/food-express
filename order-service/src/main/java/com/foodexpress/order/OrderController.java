package com.foodexpress.order;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
  private final OrderService service;

  public OrderController(OrderService service) { this.service = service; }

  public record ItemRequest(@NotNull Long dishId, @Min(1) int quantity) {}
  public record CreateOrderRequest(@NotNull Long restaurantId, @NotBlank String deliveryAddress, @NotEmpty List<@Valid ItemRequest> items) {}
  public record StatusRequest(@NotNull OrderStatus status) {}

  @PostMapping
  @PreAuthorize("hasRole('CLIENT')")
  @ResponseStatus(HttpStatus.CREATED)
  public Order create(@Valid @RequestBody CreateOrderRequest r, JwtAuthenticationToken auth) {
    var lines = r.items().stream().map(i -> new OrderService.Line(i.dishId(), i.quantity())).toList();
    return service.create(new OrderService.CreateCommand(r.restaurantId(), r.deliveryAddress(), lines), auth);
  }

  @GetMapping("/my-orders")
  public List<Order> mine(JwtAuthenticationToken auth) { return service.mine(auth); }

  @GetMapping("/restaurant")
  @PreAuthorize("hasAnyRole('RESTAURANT','ADMIN')")
  public List<Order> restaurantOrders(JwtAuthenticationToken auth) { return service.forRestaurant(auth); }

  @GetMapping
  @PreAuthorize("hasRole('ADMIN')")
  public List<Order> all() { return service.all(); }

  @GetMapping("/{id}")
  public Order get(@PathVariable Long id, JwtAuthenticationToken auth) { return service.get(id, auth); }

  @PatchMapping("/{id}/status")
  @PreAuthorize("hasAnyRole('RESTAURANT','ADMIN')")
  public Order status(@PathVariable Long id, @Valid @RequestBody StatusRequest r, JwtAuthenticationToken auth) {
    return service.updateStatus(id, r.status(), auth);
  }

  @PostMapping("/{id}/cancel")
  public Order cancel(@PathVariable Long id, JwtAuthenticationToken auth) { return service.cancel(id, auth); }
}
