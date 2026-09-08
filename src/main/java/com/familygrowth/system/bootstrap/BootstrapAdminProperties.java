package com.familygrowth.system.bootstrap;import org.springframework.boot.context.properties.ConfigurationProperties;
@ConfigurationProperties("children-assistantor.bootstrap-admin")public record BootstrapAdminProperties(boolean enabled,String username,String password,String nickname){}
