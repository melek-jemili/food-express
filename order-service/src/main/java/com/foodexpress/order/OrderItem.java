package com.foodexpress.order;

import jakarta.persistence.*;
import java.math.BigDecimal;

/** Instantane du plat et de son prix au moment de la commande. */
@Entity
@Table(name = "order_items")
public class OrderItem {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
  public Long dishId;
  public String dishNameSnapshot;
  public BigDecimal unitPriceSnapshot;
  public int quantity;
  public BigDecimal subtotal;
}
