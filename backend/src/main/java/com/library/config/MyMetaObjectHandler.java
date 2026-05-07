package com.library.config;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Component
public class MyMetaObjectHandler implements MetaObjectHandler {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public void insertFill(MetaObject metaObject) {
        String now = LocalDateTime.now().format(FMT);
        this.strictInsertFill(metaObject, "createdAt", String.class, now);
        this.strictInsertFill(metaObject, "updatedAt", String.class, now);
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        String now = LocalDateTime.now().format(FMT);
        this.strictUpdateFill(metaObject, "updatedAt", String.class, now);
    }
}
