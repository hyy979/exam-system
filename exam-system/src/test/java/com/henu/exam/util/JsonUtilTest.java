package com.henu.exam.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.henu.exam.entity.User;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class JsonUtilTest {

    @Test
    public void testSerializeAndDeserializeUser() throws Exception {
        User u = new User();
        u.setId(1);
        u.setUsername("admin");
        u.setName("系统管理员");
        u.setRole(1);
        u.setIsAdmin(1);

        ObjectMapper mapper = JsonUtil.getMapper();
        String json = mapper.writeValueAsString(u);

        assertTrue(json.contains("\"username\":\"admin\""));
        assertTrue(json.contains("\"name\":\"系统管理员\""));

        User back = mapper.readValue(json, User.class);
        assertEquals("admin", back.getUsername());
        assertEquals("系统管理员", back.getName());
        assertEquals(1, back.getRole());
        assertEquals(1, back.getIsAdmin());
    }

    @Test
    public void testSerializeMap() throws Exception {
        Map<String, Object> map = new HashMap<>();
        map.put("code", 200);
        map.put("msg", "成功");

        String json = JsonUtil.getMapper().writeValueAsString(map);
        assertTrue(json.contains("\"code\":200"));
        assertTrue(json.contains("\"msg\":\"成功\""));
    }
}