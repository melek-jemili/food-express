package com.foodexpress.user;

import jakarta.persistence.*;

@Entity
@Table(name = "addresses")
public class Address {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
  public Long userId;
  public String street;
  public String city;
  public String postalCode;
  public boolean defaultAddress;
}
