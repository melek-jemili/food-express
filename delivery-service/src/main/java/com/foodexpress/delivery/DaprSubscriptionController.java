package com.foodexpress.delivery;

import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

/** Endpoints appeles par le sidecar Dapr : abonnement a OrderReady. */
@RestController
@RequestMapping("/dapr")
public class DaprSubscriptionController {
  private final DeliveryService service;

  public DaprSubscriptionController(DeliveryService service) { this.service = service; }

  @GetMapping("/subscribe")
  public List<Map<String, String>> subscribe() {
    return List.of(Map.of("pubsubname", "pubsub", "topic", "order-ready", "route", "/dapr/events/order-ready"));
  }

  @SuppressWarnings("unchecked")
  @PostMapping("/events/order-ready")
  public void orderReady(@RequestBody Map<String, Object> cloudEvent) {
    service.onOrderReady((Map<String, Object>) cloudEvent.get("data"));
  }
}
