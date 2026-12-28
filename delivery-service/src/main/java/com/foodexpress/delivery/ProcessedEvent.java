package com.foodexpress.delivery;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.time.Instant;

/** Table d'idempotence : un meme eventId n'est jamais traite deux fois. */
@Entity
public class ProcessedEvent {
  @Id public String eventId;
  public Instant processedAt = Instant.now();
  public ProcessedEvent() {}
  public ProcessedEvent(String eventId) { this.eventId = eventId; }
}
