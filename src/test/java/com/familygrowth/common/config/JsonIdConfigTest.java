package com.familygrowth.common.config;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import static org.assertj.core.api.Assertions.*;
class JsonIdConfigTest {
    record Result(long childId,Long id,long total,long ageMonths) {}
    @Test void identifiersStayExactAndCountersStayNumeric() {
        var json=JsonMapper.builder().addModule(new JsonIdConfig().browserSafeIdentifiers()).build();
        var tree=json.readTree(json.writeValueAsString(new Result(2096952128910606338L,1L,7,84)));
        assertThat(tree.get("childId").asString()).isEqualTo("2096952128910606338");
        assertThat(tree.get("id").isString()).isTrue();
        assertThat(tree.get("total").isIntegralNumber()).isTrue();
        assertThat(tree.get("ageMonths").asInt()).isEqualTo(84);
    }
}
