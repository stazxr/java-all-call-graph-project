package demo.lineage.service;

import demo.lineage.mapper.*;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class MybatisScenarioService {
    private final UserMapper userMapper;
    private final OrderMapper orderMapper;

    public MybatisScenarioService(UserMapper userMapper, OrderMapper orderMapper) {
        this.userMapper = userMapper;
        this.orderMapper = orderMapper;
    }

    public void mybatisRead(Long id) {
        userMapper.selectAnnotation(id);
        userMapper.selectById(id);
        userMapper.search(Collections.<String, Object>singletonMap("id", id));
        userMapper.selectByProvider("alice");
        orderMapper.findOrder(id);
        orderMapper.findByUser(id);
    }

    public void mybatisWrite(Long id) {
        UserRecord u = new UserRecord();
        u.setId(id);
        u.setUserName("demo");
        userMapper.insertUser(u);
        userMapper.updateUser(u);
        orderMapper.saveOrder(id, id, 100);
    }

    public void mybatisDelete(Long id) {
        userMapper.deleteUser(id);
    }

    public void mybatisBatch(List<UserRecord> users) {
        userMapper.batchInsert(users);
        userMapper.batchUpdate(users);
    }

    public void mybatisDynamic(Map<String, Object> condition) {
        userMapper.search(condition);
        orderMapper.findByCondition(condition);
    }
}
