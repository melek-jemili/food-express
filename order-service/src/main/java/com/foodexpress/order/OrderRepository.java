package com.foodexpress.order;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<Order, Long> {
  List<Order> findByCustomerSubjectOrderByCreatedAtDesc(String customerSubject);
  List<Order> findByRestaurantOwnerSubjectOrderByCreatedAtDesc(String ownerSubject);
  List<Order> findAllByOrderByCreatedAtDesc();
}
