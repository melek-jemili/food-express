package com.foodexpress.order;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class OrderStatusTest {
  @Test
  void happyPath() {
    assertTrue(OrderStatus.PENDING.canGoTo(OrderStatus.ACCEPTED));
    assertTrue(OrderStatus.ACCEPTED.canGoTo(OrderStatus.READY));
    assertTrue(OrderStatus.READY.canGoTo(OrderStatus.DELIVERY_ASSIGNED));
    assertTrue(OrderStatus.DELIVERY_ASSIGNED.canGoTo(OrderStatus.DELIVERED));
  }

  @Test
  void forbiddenTransitions() {
    assertFalse(OrderStatus.DELIVERED.canGoTo(OrderStatus.PENDING));
    assertFalse(OrderStatus.ACCEPTED.canGoTo(OrderStatus.CANCELLED));
    assertFalse(OrderStatus.PENDING.canGoTo(OrderStatus.READY));
  }
}
