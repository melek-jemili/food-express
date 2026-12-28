package com.foodexpress.delivery.messaging;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.client.RestClient;

/** Client minimal de l'API HTTP du sidecar Dapr (Pub/Sub + Service Invocation), avec timeouts. */
@Component
public class DaprClient {
  private static final Logger log = LoggerFactory.getLogger(DaprClient.class);
  private final RestClient rc;

  public DaprClient(@Value("${dapr.http-port}") int port) {
    SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
    f.setConnectTimeout(2000);
    f.setReadTimeout(5000);
    this.rc = RestClient.builder().baseUrl("http://localhost:" + port).requestFactory(f).build();
  }

  /** Publie un evenement (enveloppe JSON commune) APRES le commit de la transaction en cours. */
  public void publish(String topic, String eventType, String aggregateId, Map<String, Object> payload) {
    Map<String, Object> ev = new LinkedHashMap<>();
    ev.put("eventId", UUID.randomUUID().toString());
    ev.put("eventType", eventType);
    ev.put("eventVersion", 1);
    ev.put("occurredAt", Instant.now().toString());
    ev.put("aggregateId", aggregateId);
    ev.put("payload", payload);
    Runnable send = () -> {
      try {
        rc.post().uri("/v1.0/publish/pubsub/" + topic).contentType(MediaType.APPLICATION_JSON).body(ev).retrieve().toBodilessEntity();
      } catch (RuntimeException e) {
        log.error("Publication de {} echouee : {}", eventType, e.getMessage());
      }
    };
    if (TransactionSynchronizationManager.isSynchronizationActive()) {
      TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
        @Override public void afterCommit() { send.run(); }
      });
    } else {
      send.run();
    }
  }

  /** Service Invocation : appelle un autre service via Dapr en propageant le JWT de l'utilisateur. */
  public <T> T invoke(String appId, String path, String bearer, Class<T> type) {
    return rc.get().uri("/v1.0/invoke/" + appId + "/method/" + path)
        .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearer).retrieve().body(type);
  }
}
