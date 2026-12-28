package com.foodexpress.delivery;

import com.foodexpress.delivery.config.AuthUtil;
import com.foodexpress.delivery.messaging.DaprClient;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DeliveryService {
  private static final Logger log = LoggerFactory.getLogger(DeliveryService.class);
  private final DeliveryRepository repo;
  private final ProcessedEventRepository processed;
  private final DaprClient dapr;

  public DeliveryService(DeliveryRepository repo, ProcessedEventRepository processed, DaprClient dapr) {
    this.repo = repo;
    this.processed = processed;
    this.dapr = dapr;
  }

  private static ResponseStatusException err(HttpStatus s, String m) { return new ResponseStatusException(s, m); }

  private Delivery find(Long id) { return repo.findById(id).orElseThrow(() -> err(HttpStatus.NOT_FOUND, "Livraison introuvable")); }

  private Map<String, Object> payload(Delivery d) {
    Map<String, Object> p = new LinkedHashMap<>();
    p.put("deliveryId", d.id);
    p.put("orderId", d.orderId);
    p.put("courierSubject", d.courierSubject);
    p.put("status", d.status.name());
    return p;
  }

  @Transactional
  public Delivery create(Long orderId, String address) {
    if (repo.existsByOrderId(orderId)) throw err(HttpStatus.CONFLICT, "Livraison deja creee pour cette commande");
    Delivery d = new Delivery();
    d.orderId = orderId;
    d.deliveryAddress = address;
    return repo.save(d);
  }

  public List<Delivery> available() { return repo.findByStatus(DeliveryStatus.AVAILABLE); }
  public List<Delivery> mine(JwtAuthenticationToken auth) { return repo.findByCourierSubjectOrderByCreatedAtDesc(AuthUtil.sub(auth)); }
  public List<Delivery> all() { return repo.findAll(); }
  public Delivery get(Long id) { return find(id); }

  @Transactional
  public Delivery assign(Long id, String courierSubjectParam, JwtAuthenticationToken auth) {
    Delivery d = find(id);
    if (d.status != DeliveryStatus.AVAILABLE) throw err(HttpStatus.CONFLICT, "Livraison deja prise en charge");
    String courier = AuthUtil.isAdmin(auth) && courierSubjectParam != null ? courierSubjectParam : AuthUtil.sub(auth);
    d.courierSubject = courier;
    d.status = DeliveryStatus.ASSIGNED;
    d.assignedAt = Instant.now();
    repo.save(d);
    dapr.publish("delivery-assigned", "DeliveryAssigned", String.valueOf(d.orderId), payload(d));
    return d;
  }

  @Transactional
  public Delivery updateStatus(Long id, DeliveryStatus next, JwtAuthenticationToken auth) {
    Delivery d = find(id);
    if (!AuthUtil.isAdmin(auth) && !AuthUtil.sub(auth).equals(d.courierSubject))
      throw err(HttpStatus.FORBIDDEN, "Cette livraison ne vous est pas affectee");
    boolean ok = (d.status == DeliveryStatus.ASSIGNED && next == DeliveryStatus.PICKED_UP)
        || (d.status == DeliveryStatus.PICKED_UP && next == DeliveryStatus.DELIVERED);
    if (!ok) throw err(HttpStatus.CONFLICT, "Transition impossible : " + d.status + " -> " + next);
    d.status = next;
    if (next == DeliveryStatus.DELIVERED) d.deliveredAt = Instant.now();
    repo.save(d);
    if (next == DeliveryStatus.DELIVERED) dapr.publish("delivery-completed", "DeliveryCompleted", String.valueOf(d.orderId), payload(d));
    return d;
  }

  /** Consommateur de OrderReady, idempotent (eventId + contrainte d'unicite sur orderId). */
  @SuppressWarnings("unchecked")
  @Transactional
  public void onOrderReady(Map<String, Object> envelope) {
    String eventId = (String) envelope.get("eventId");
    if (eventId == null || processed.existsById(eventId)) return;
    Map<String, Object> p = (Map<String, Object>) envelope.get("payload");
    Long orderId = ((Number) p.get("orderId")).longValue();
    if (repo.existsByOrderId(orderId)) {
      log.info("Livraison deja existante pour la commande {} : evenement ignore", orderId);
    } else {
      Delivery d = new Delivery();
      d.orderId = orderId;
      d.deliveryAddress = (String) p.get("deliveryAddress");
      repo.save(d);
    }
    processed.save(new ProcessedEvent(eventId));
  }
}
