package com.foodexpress.restaurant;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DishRepository extends JpaRepository<Dish, Long> {
  List<Dish> findByRestaurantId(Long restaurantId);
}
