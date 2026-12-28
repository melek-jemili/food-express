package com.foodexpress.order;

public enum OrderStatus {
  PENDING, ACCEPTED, REJECTED, PREPARING, READY, DELIVERY_ASSIGNED, DELIVERED, CANCELLED;

  /** Machine a etats du cycle de vie d'une commande. */
  public boolean canGoTo(OrderStatus next) {
    return switch (this) {
      case PENDING -> next == ACCEPTED || next == REJECTED || next == CANCELLED;
      case ACCEPTED -> next == PREPARING || next == READY;
      case PREPARING -> next == READY;
      case READY -> next == DELIVERY_ASSIGNED;
      case DELIVERY_ASSIGNED -> next == DELIVERED;
      default -> false;
    };
  }
}
