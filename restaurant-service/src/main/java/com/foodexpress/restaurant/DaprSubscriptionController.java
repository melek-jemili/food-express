package com.foodexpress.restaurant;

import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

/** Endpoints appeles par le sidecar Dapr : abonnement a OrderCreated. */
@RestController
@RequestMapping("/dapr")
public class DaprSubscriptionController {
  private static final Logger log = LoggerFactory.getLogger(DaprSubscriptionController.class);

  @GetMapping("/subscribe")
  public List<Map<String, String>> subscribe() {
    return List.of(Map.of("pubsubname", "pubsub", "topic", "order-created", "route", "/dapr/events/order-created"));
  }

  @PostMapping("/events/order-created")
  public void orderCreated(@RequestBody Map<String, Object> cloudEvent) {
    log.info("OrderCreated recu : {}", cloudEvent.get("data"));
  }
}
