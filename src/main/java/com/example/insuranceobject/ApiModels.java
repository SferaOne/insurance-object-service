package com.example.insuranceobject;
import com.fasterxml.jackson.databind.JsonNode; import java.time.OffsetDateTime; import java.util.Map; import java.util.UUID;
final class ApiModels {
 record CreateObjectRequest(String objectType, Map<String,Object> data) {}
 record UpdateObjectRequest(Map<String,Object> data) {}
 record ObjectResponse(UUID objectId,String objectType,String status,long version,JsonNode document,OffsetDateTime updatedAt) {}
}
