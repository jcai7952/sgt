package com.sgt.admin.service;

import com.sgt.common.entity.ABTest;
import com.sgt.common.mapper.ABTestMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

/**
 * A/B 测试服务
 * 
 * 面试亮点：流量分桶、实验配置、效果对比
 */
@Service
@RequiredArgsConstructor
public class ABTestService {

    private final ABTestMapper testMapper;

    public List<ABTest> listAll() {
        return testMapper.selectList(null);
    }

    public ABTest getById(Long id) {
        return testMapper.selectById(id);
    }

    public ABTest create(ABTest test) {
        test.setCreateTime(LocalDateTime.now());
        test.setStatus(1);
        testMapper.insert(test);
        return test;
    }

    public ABTest update(ABTest test) {
        test.setUpdateTime(LocalDateTime.now());
        testMapper.updateById(test);
        return test;
    }

    public void delete(Long id) {
        testMapper.deleteById(id);
    }

    /**
     * 启动实验
     */
    public void start(Long id) {
        ABTest test = testMapper.selectById(id);
        if (test != null) {
            test.setStatus(2); // 2-运行中
            testMapper.updateById(test);
        }
    }

    /**
     * 停止实验
     */
    public void stop(Long id) {
        ABTest test = testMapper.selectById(id);
        if (test != null) {
            test.setStatus(3); // 3-已结束
            testMapper.updateById(test);
        }
    }
}
