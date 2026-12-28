package com.foodexpress.delivery;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "deliveries")
public class Delivery {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
  @Column(unique = true, nullable = false) public Long orderId;
  public String courierSubject;
  public String deliveryAddress;
  @Enumerated(EnumType.STRING) public DeliveryStatus status = DeliveryStatus.AVAILABLE;
  public Instant createdAt = Instant.now();
  public Instant assignedAt;
  public Instant deliveredAt;
  /** Verrou optimiste : deux livreurs ne peuvent pas prendre la meme livraison. */
  @Version public Long version;
}
