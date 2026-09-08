package com.familygrowth.common.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.apache.ibatis.reflection.MetaObject;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.*;
import java.time.LocalDateTime;
import com.familygrowth.system.security.SecurityUtils;

@Configuration
@MapperScan("com.familygrowth.**.mapper")
public class PersistenceConfig {
    @Bean MybatisPlusInterceptor mybatisPlusInterceptor() {
        var interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        return interceptor;
    }
    @Bean MetaObjectHandler metaObjectHandler() {
        return new MetaObjectHandler() {
            public void insertFill(MetaObject metaObject) {
                long operator = SecurityUtils.currentUserIdOrNull() == null ? 0L : SecurityUtils.currentUserIdOrNull();
                strictInsertFill(metaObject, "createdAt", LocalDateTime.class, LocalDateTime.now());
                strictInsertFill(metaObject, "updatedAt", LocalDateTime.class, LocalDateTime.now());
                strictInsertFill(metaObject, "createdBy", Long.class, operator);
                strictInsertFill(metaObject, "updatedBy", Long.class, operator);
                strictInsertFill(metaObject, "deleted", Integer.class, 0);
                strictInsertFill(metaObject, "status", String.class, "ACTIVE");
            }
            public void updateFill(MetaObject metaObject) {
                long operator = SecurityUtils.currentUserIdOrNull() == null ? 0L : SecurityUtils.currentUserIdOrNull();
                setFieldValByName("updatedAt", LocalDateTime.now(), metaObject);
                setFieldValByName("updatedBy", operator, metaObject);
            }
        };
    }
}
