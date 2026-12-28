package com.foodexpress.order;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
public class Order {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
  public String customerSubject;
  public Long restaurantId;
  /** Instantane du proprietaire du restaurant : evite toute jointure inter-services. */
  public String restaurantOwnerSubject;
  public String restaurantName;
  public String deliveryAddress;
  public BigDecimal totalAmount;
  @Enumerated(EnumType.STRING) public OrderStatus status;
  public Instant createdAt = Instant.now();
  @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
  @JoinColumn(name = "order_id")
  public List<OrderItem> items = new ArrayList<>();
}
