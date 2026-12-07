package com.example.insuranceobject;

import com.example.insuranceobject.ApiModels.*;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.*;

@Service
class ObjectService {
    private final JdbcTemplate db;
    private final ObjectMapper json;

    ObjectService(JdbcTemplate d, ObjectMapper j) {
        db = d;
        json = j;
    }

    @Transactional
    ObjectResponse create(CreateObjectRequest req) {
        return createInternal(req, null);
    }

    @Transactional
    ObjectResponse createFromPolicy(UUID requestId, UUID policyId, String relationType, CreateObjectRequest req) {
        var old = db.query("select object_id from insurance_object.integration_request where request_id=?", (rs, n) -> (UUID) rs.getObject(1), requestId);
        if (!old.isEmpty()) return get(old.get(0));
        var o = createInternal(req, requestId);
        db.update("insert into insurance_object.integration_request(request_id,object_id,source_system) values (?,?,'POLICY')", requestId, o.objectId());
        ObjectNode e = json.createObjectNode().put("requestId", requestId.toString()).put("policyId", policyId.toString()).put("relationType", relationType).put("objectId", o.objectId().toString()).put("status", o.status()).put("occurredAt", Instant.now().toString());
        outbox(o.objectId(), "insurance-object.resolved", e);
        return o;
    }

    private ObjectResponse createInternal(CreateObjectRequest req, UUID ignored) {
        if (req.objectType() == null || req.objectType().isBlank())
            throw new IllegalArgumentException("objectType required");
        UUID id = UuidV7.next();
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        String type = req.objectType().toUpperCase(Locale.ROOT);
        db.update("insert into insurance_object.insurance_object(id,object_type,status,created_at,updated_at) values (?,?,'ACTIVE',?,?)", id, type, now, now);
        apply(id, req.data(), now, "POLICY");
        rebuild(id, now);
        outbox(id, "insurance-object.created", json.createObjectNode().put("objectId", id.toString()));
        return get(id);
    }

    @Transactional
    ObjectResponse update(UUID id, UpdateObjectRequest req) {
        get(id);
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        apply(id, req.data(), now, "API");
        db.update("update insurance_object.insurance_object set updated_at=? where id=?", now, id);
        rebuild(id, now);
        return get(id);
    }

    ObjectResponse get(UUID id) {
        return db.queryForObject("select object_id,object_type,status,version,document::text,updated_at from insurance_object.object_projection where object_id=?", (rs, n) -> new ObjectResponse((UUID) rs.getObject(1), rs.getString(2), rs.getString(3), rs.getLong(4), read(rs.getString(5)), rs.getObject(6, OffsetDateTime.class)), id);
    }

    private void apply(UUID id, Map<String, Object> data, OffsetDateTime now, String source) {
        if (data == null) return;
        data.forEach((k, v) -> {
            if (k == null || k.isBlank()) throw new IllegalArgumentException("attribute key required");
            db.update("update insurance_object.object_attribute set valid_to=? where object_id=? and attribute_key=? and valid_to is null", now, id, k);
            try {
                db.update("insert into insurance_object.object_attribute(id,object_id,attribute_key,value,valid_from,source) values (?,?,?,?::jsonb,?,?)", UuidV7.next(), id, k, json.writeValueAsString(v), now, source);
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
    }

    private void rebuild(UUID id, OffsetDateTime now) {
        var meta = db.queryForMap("select object_type,status from insurance_object.insurance_object where id=?", id);
        ObjectNode doc = json.createObjectNode();
        db.query("select attribute_key,value::text from insurance_object.object_attribute where object_id=? and valid_to is null order by attribute_key", rs -> {
            doc.set(rs.getString(1), read(rs.getString(2)));
        }, id);
        db.update("insert into insurance_object.object_projection(object_id,object_type,status,document,version,updated_at) values (?,?,?,?::jsonb,1,?) on conflict(object_id) do update set object_type=excluded.object_type,status=excluded.status,document=excluded.document,version=object_projection.version+1,updated_at=excluded.updated_at", id, meta.get("object_type"), meta.get("status"), doc.toString(), now);
    }

    private void outbox(UUID id, String type, JsonNode p) {
        db.update("insert into insurance_object.outbox_event(id,aggregate_id,event_type,payload) values (?,?,?,?::jsonb)", UuidV7.next(), id, type, p.toString());
    }

    private JsonNode read(String s) {
        try {
            return json.readTree(s);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
