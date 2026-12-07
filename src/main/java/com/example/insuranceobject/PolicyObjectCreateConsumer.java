package com.example.insuranceobject;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.nats.client.*;
import io.nats.client.api.*;
import jakarta.annotation.*;
import org.springframework.stereotype.Component;

import java.time.*;
import java.util.*;

@Component
class PolicyObjectCreateConsumer {
    record Request(UUID requestId, UUID policyId, String relationType, String objectType, Map<String, Object> data,
                   Instant occurredAt) {
    }

    private final Connection n;
    private final ObjectMapper j;
    private final ObjectService s;
    private JetStreamSubscription sub;
    private Thread worker;

    PolicyObjectCreateConsumer(Connection n, ObjectMapper j, ObjectService s) {
        this.n = n;
        this.j = j;
        this.s = s;
    }

    @PostConstruct
    void start() throws Exception {
        NatsConfig.ensure(n);
        var cc = ConsumerConfiguration.builder().durable("insurance-object-policy-create-v1").ackPolicy(AckPolicy.Explicit).build();
        sub = n.jetStream().subscribe(NatsConfig.CREATE, PushSubscribeOptions.builder().durable("insurance-object-policy-create-v1").configuration(cc).build());
        worker = Thread.ofVirtual().start(() -> {
            while (!Thread.currentThread().isInterrupted()) try {
                var m = sub.nextMessage(Duration.ofSeconds(1));
                if (m == null) continue;
                var r = j.readValue(m.getData(), Request.class);
                s.createFromPolicy(r.requestId(), r.policyId(), r.relationType(), new ApiModels.CreateObjectRequest(r.objectType(), r.data()));
                m.ack();
            } catch (Exception ignored) {
            }
        });
    }

    @PreDestroy
    void stop() {
        if (worker != null) worker.interrupt();
    }
}
