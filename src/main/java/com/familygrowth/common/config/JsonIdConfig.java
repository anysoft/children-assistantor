package com.familygrowth.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.*;
import tools.jackson.databind.module.SimpleModule;

/** Keep Snowflake identifiers lossless in browsers; counters and ages remain numbers. */
@Configuration
public class JsonIdConfig {
    @Bean
    public SimpleModule browserSafeIdentifiers() {
        var module=new SimpleModule("browser-safe-identifiers");
        var serializer=new IdentifierSerializer(false);
        module.addSerializer(Long.class,serializer);
        module.addSerializer(Long.TYPE,serializer);
        return module;
    }
    static final class IdentifierSerializer extends ValueSerializer<Long> {
        private final boolean identifier;
        IdentifierSerializer(boolean identifier){this.identifier=identifier;}
        @Override public ValueSerializer<?> createContextual(SerializationContext context,BeanProperty property){
            String name=property==null?"":property.getName();
            return new IdentifierSerializer(name.equals("id")||name.endsWith("Id")||name.endsWith("Ids")||name.endsWith("By"));
        }
        @Override public void serialize(Long value,JsonGenerator generator,SerializationContext context){
            if(identifier||value>9007199254740991L||value< -9007199254740991L)generator.writeString(value.toString());
            else generator.writeNumber(value);
        }
    }
}
