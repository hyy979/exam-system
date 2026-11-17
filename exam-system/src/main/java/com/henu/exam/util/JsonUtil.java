package com.henu.exam.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

// JSON 序列化工具类，统一配置 ObjectMapper
public class JsonUtil {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    static {
        // 注册 Java 8 时间类型模块，支持 LocalDateTime 序列化
        MAPPER.registerModule(new JavaTimeModule());
    }

    public static ObjectMapper getMapper() {
        return MAPPER;
    }
}
