package com.foodexpress.restaurant;

import jakarta.persistence.*;

@Entity
@Table(name = "restaurants")
public class Restaurant {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
  @Column(nullable = false) public String ownerSubject;
  public String name;
  @Column(length = 1000) public String description;
  public String address;
  public boolean active = true;
}
