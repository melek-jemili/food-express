package com.foodexpress.restaurant;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, Long> {
  List<Category> findByRestaurantId(Long restaurantId);
}
