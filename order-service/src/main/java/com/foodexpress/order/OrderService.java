package com.foodexpress.order;

import com.foodexpress.order.config.AuthUtil;
import com.foodexpress.order.messaging.DaprClient;
import java.math.BigDecimal;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OrderService {
  private static final Logger log = LoggerFactory.getLogger(OrderService.class);
  private static final Set<OrderStatus> RESTAURANT_STATUSES = EnumSet.of(OrderStatus.ACCEPTED, OrderStatus.REJECTED, OrderStatus.PREPARING, OrderStatus.READY);

  public record Line(Long dishId, int quantity) {}
  public record CreateCommand(Long restaurantId, String deliveryAddress, List<Line> items) {}
  record DishDto(Long id, Long restaurantId, String name, BigDecimal price, boolean available) {}
  record RestaurantDto(Long id, String ownerSubject, String name, boolean active) {}
  record RestaurantDetailDto(RestaurantDto restaurant, List<DishDto> dishes) {}

  private final OrderRepository orders;
  private final ProcessedEventRepository processed;
  private final DaprClient dapr;

  public OrderService(OrderRepository orders, ProcessedEventRepository processed, DaprClient dapr) {
    this.orders = orders;
    this.processed = processed;
    this.dapr = dapr;
  }

  private static ResponseStatusException err(HttpStatus s, String m) { return new ResponseStatusException(s, m); }

  private Map<String, Object> payload(Order o) {
    Map<String, Object> p = new LinkedHashMap<>();
    p.put("orderId", o.id);
    p.put("customerSubject", o.customerSubject);
    p.put("restaurantId", o.restaurantId);
    p.put("deliveryAddress", o.deliveryAddress);
    p.put("totalAmount", o.totalAmount);
    p.put("status", o.status.name());
    return p;
  }

  @Transactional
  public Order create(CreateCommand c, JwtAuthenticationToken auth) {
    RestaurantDetailDto d;
    try {
      // Service Invocation via Dapr : verification de la disponibilite aupres de Restaurant Service
      d = dapr.invoke("restaurant-service", "api/restaurants/" + c.restaurantId(), auth.getToken().getTokenValue(), RestaurantDetailDto.class);
    } catch (HttpClientErrorException.NotFound e) {
      throw err(HttpStatus.NOT_FOUND, "Restaurant introuvable");
    } catch (RestClientException e) {
      log.error("Restaurant Service indisponible : {}", e.getMessage());
      throw err(HttpStatus.SERVICE_UNAVAILABLE, "Restaurant Service indisponible, reessayez plus tard");
    }
    if (d == null || d.restaurant() == null || !d.restaurant().active())
      throw err(HttpStatus.CONFLICT, "Restaurant indisponible");
    Map<Long, DishDto> byId = d.dishes().stream().collect(Collectors.toMap(DishDto::id, Function.identity()));

    Order o = new Order();
    o.customerSubject = AuthUtil.sub(auth);
    o.restaurantId = c.restaurantId();
    o.restaurantOwnerSubject = d.restaurant().ownerSubject();
    o.restaurantName = d.restaurant().name();
    o.deliveryAddress = c.deliveryAddress();
    o.status = OrderStatus.PENDING;
    BigDecimal total = BigDecimal.ZERO;
    for (Line l : c.items()) {
      DishDto dish = byId.get(l.dishId());
      if (dish == null) throw err(HttpStatus.BAD_REQUEST, "Plat " + l.dishId() + " absent de ce restaurant");
      if (!dish.available()) throw err(HttpStatus.CONFLICT, "Plat indisponible : " + dish.name());
      OrderItem it = new OrderItem();
      it.dishId = dish.id();
      it.dishNameSnapshot = dish.name();
      it.unitPriceSnapshot = dish.price();
      it.quantity = l.quantity();
      it.subtotal = dish.price().multiply(BigDecimal.valueOf(l.quantity()));
      total = total.add(it.subtotal);
      o.items.add(it);
    }
    o.totalAmount = total;
    orders.save(o);
    dapr.publish("order-created", "OrderCreated", String.valueOf(o.id), payload(o));
    return o;
  }

  public Order get(Long id, JwtAuthenticationToken auth) {
    Order o = orders.findById(id).orElseThrow(() -> err(HttpStatus.NOT_FOUND, "Commande introuvable"));
    String sub = AuthUtil.sub(auth);
    if (!AuthUtil.isAdmin(auth) && !sub.equals(o.customerSubject) && !sub.equals(o.restaurantOwnerSubject))
      throw err(HttpStatus.FORBIDDEN, "Acces refuse");
    return o;
  }

  public List<Order> mine(JwtAuthenticationToken auth) { return orders.findByCustomerSubjectOrderByCreatedAtDesc(AuthUtil.sub(auth)); }
  public List<Order> forRestaurant(JwtAuthenticationToken auth) { return orders.findByRestaurantOwnerSubjectOrderByCreatedAtDesc(AuthUtil.sub(auth)); }
  public List<Order> all() { return orders.findAllByOrderByCreatedAtDesc(); }

  @Transactional
  public Order updateStatus(Long id, OrderStatus next, JwtAuthenticationToken auth) {
    Order o = orders.findById(id).orElseThrow(() -> err(HttpStatus.NOT_FOUND, "Commande introuvable"));
    boolean admin = AuthUtil.isAdmin(auth);
    if (!admin && !AuthUtil.sub(auth).equals(o.restaurantOwnerSubject))
      throw err(HttpStatus.FORBIDDEN, "Cette commande ne concerne pas votre restaurant");
    if (!admin && !RESTAURANT_STATUSES.contains(next))
      throw err(HttpStatus.FORBIDDEN, "Statut non autorise pour un restaurateur");
    return transition(o, next);
  }

  @Transactional
  public Order cancel(Long id, JwtAuthenticationToken auth) {
    Order o = orders.findById(id).orElseThrow(() -> err(HttpStatus.NOT_FOUND, "Commande introuvable"));
    if (!AuthUtil.isAdmin(auth) && !AuthUtil.sub(auth).equals(o.customerSubject))
      throw err(HttpStatus.FORBIDDEN, "Acces refuse");
    return transition(o, OrderStatus.CANCELLED); // autorise uniquement depuis PENDING
  }

  private Order transition(Order o, OrderStatus next) {
    if (!o.status.canGoTo(next))
      throw err(HttpStatus.CONFLICT, "Transition impossible : " + o.status + " -> " + next);
    o.status = next;
    orders.save(o);
    if (next == OrderStatus.ACCEPTED) dapr.publish("order-accepted", "OrderAccepted", String.valueOf(o.id), payload(o));
    if (next == OrderStatus.READY) dapr.publish("order-ready", "OrderReady", String.valueOf(o.id), payload(o));
    return o;
  }

  // ---- Consommateurs d'evenements (idempotents) ----

  @SuppressWarnings("unchecked")
  @Transactional
  public void onDeliveryEvent(Map<String, Object> envelope, boolean completed) {
    String eventId = (String) envelope.get("eventId");
    if (eventId == null || processed.existsById(eventId)) return;
    Map<String, Object> p = (Map<String, Object>) envelope.get("payload");
    Long orderId = ((Number) p.get("orderId")).longValue();
    orders.findById(orderId).ifPresentOrElse(o -> {
      if (completed && (o.status == OrderStatus.DELIVERY_ASSIGNED || o.status == OrderStatus.READY)) o.status = OrderStatus.DELIVERED;
      else if (!completed && o.status == OrderStatus.READY) o.status = OrderStatus.DELIVERY_ASSIGNED;
      else log.warn("Evenement {} ignore pour la commande {} (statut {})", completed ? "DeliveryCompleted" : "DeliveryAssigned", orderId, o.status);
      orders.save(o);
    }, () -> log.warn("Commande {} inconnue", orderId));
    processed.save(new ProcessedEvent(eventId));
  }
}
