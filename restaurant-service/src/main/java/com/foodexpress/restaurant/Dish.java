package com.foodexpress.restaurant;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "dishes")
public class Dish {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
  public Long restaurantId;
  public Long categoryId;
  public String name;
  @Column(length = 1000) public String description;
  @Column(precision = 10, scale = 2) public BigDecimal price;
  public boolean available = true;
}
