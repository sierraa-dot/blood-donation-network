package tn.bdn.config;

import java.nio.ByteBuffer;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.cache.RedisCacheConfiguration;

class CacheConfigTest {

    record SampleRequest(Long id, String status, Instant createdAt) {}

    @Test
    @SuppressWarnings("unchecked")
    void redisSerializer_shouldSerializeAndDeserializeJavaRecords() {
        CacheConfig cacheConfig = new CacheConfig();
        RedisCacheConfiguration configuration = cacheConfig.typedListConfig(
            cacheConfig.redisObjectMapper(), SampleRequest.class, Duration.ofMinutes(1));
        var serializationPair = configuration.getValueSerializationPair();

        List<SampleRequest> original = List.of(
                new SampleRequest(1L, "ACTIVE", Instant.parse("2026-12-26T20:00:00Z"))
        );

        ByteBuffer bytes = serializationPair.getWriter().write(original);
        assertNotNull(bytes);

        List<SampleRequest> deserialized = (List<SampleRequest>) serializationPair.getReader().read(bytes);
        assertEquals(original, deserialized);
    }
}
