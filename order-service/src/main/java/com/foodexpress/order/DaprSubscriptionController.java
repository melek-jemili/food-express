package com.foodexpress.order;

import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

/** Endpoints appeles par le sidecar Dapr : abonnement a DeliveryAssigned et DeliveryCompleted. */
@RestController
@RequestMapping("/dapr")
public class DaprSubscriptionController {
  private final OrderService service;

  public DaprSubscriptionController(OrderService service) { this.service = service; }

  private static Map<String, String> sub(String topic) {
    return Map.of("pubsubname", "pubsub", "topic", topic, "route", "/dapr/events/" + topic);
  }

  @GetMapping("/subscribe")
  public List<Map<String, String>> subscribe() { return List.of(sub("delivery-assigned"), sub("delivery-completed")); }

  @SuppressWarnings("unchecked")
  private static Map<String, Object> envelope(Map<String, Object> cloudEvent) { return (Map<String, Object>) cloudEvent.get("data"); }

  @PostMapping("/events/delivery-assigned")
  public void assigned(@RequestBody Map<String, Object> ce) { service.onDeliveryEvent(envelope(ce), false); }

  @PostMapping("/events/delivery-completed")
  public void completed(@RequestBody Map<String, Object> ce) { service.onDeliveryEvent(envelope(ce), true); }
}
