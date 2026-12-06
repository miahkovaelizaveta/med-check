package by.bsuir.medcheck.common.protocol;

import by.bsuir.medcheck.common.exception.ProtocolException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

public final class JsonCodec {

    private static final ObjectMapper MAPPER = createMapper();

    private JsonCodec() {
    }

    private static ObjectMapper createMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        mapper.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        return mapper;
    }

    public static ObjectMapper mapper() {
        return MAPPER;
    }

    public static byte[] toJsonBytes(Object value) {
        try {
            return MAPPER.writeValueAsString(value).getBytes(StandardCharsets.UTF_8);
        } catch (JsonProcessingException e) {
            throw new ProtocolException("Failed to serialize object to JSON", e);
        }
    }

    public static <T> T fromJsonBytes(byte[] bytes, Class<T> type) {
        try {
            return MAPPER.readValue(bytes, type);
        } catch (IOException e) {
            throw new ProtocolException("Failed to deserialize JSON to " + type.getSimpleName(), e);
        }
    }

    public static <T> T fromJsonBytes(byte[] bytes, JavaType javaType) {
        try {
            return MAPPER.readValue(bytes, javaType);
        } catch (IOException e) {
            throw new ProtocolException("Failed to deserialize JSON to " + javaType, e);
        }
    }

    public static JsonNode toJsonNode(Object value) {
        if (value == null) {
            return null;
        }
        return MAPPER.valueToTree(value);
    }

    public static <T> T treeToValue(JsonNode node, Class<T> type) {
        if (node == null || node.isNull()) {
            return null;
        }
        try {
            return MAPPER.treeToValue(node, type);
        } catch (JsonProcessingException e) {
            throw new ProtocolException("Failed to convert payload to " + type.getSimpleName(), e);
        }
    }
}