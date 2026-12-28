package com.foodexpress.delivery;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeliveryRepository extends JpaRepository<Delivery, Long> {
  boolean existsByOrderId(Long orderId);
  List<Delivery> findByStatus(DeliveryStatus status);
  List<Delivery> findByCourierSubjectOrderByCreatedAtDesc(String courierSubject);
}
