package com.bishe.platform;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/**
 * 集成测试基类
 * 使用H2内存数据库（MySQL兼容模式）
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test-mysql")
@Import(TestDataSourceConfig.class)
public abstract class MySQLIntegrationTestBase {
    // H2配置在application-test-mysql.yml中
}
