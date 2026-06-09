package com.naotou.knowledge.config;

import com.zaxxer.hikari.HikariDataSource;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * PostgreSQL 向量数据源配置
 * 数据源不注册为 DataSource Bean（避免干扰 MySQL 主数据源自动配置），
 * 通过 @PreDestroy 确保关闭时销毁 PG 连接池
 */
@Configuration
public class PgVectorConfig {

    private HikariDataSource pgDataSource;

    @Value("${spring.datasource2.url:jdbc:postgresql://localhost:5432/naotou_vector}")
    private String pgUrl;

    @Value("${spring.datasource2.username:postgres}")
    private String pgUsername;

    @Value("${spring.datasource2.password:postgres}")
    private String pgPassword;

    @Bean
    public JdbcTemplate pgJdbcTemplate() {
        this.pgDataSource = new HikariDataSource();
        pgDataSource.setJdbcUrl(pgUrl);
        pgDataSource.setUsername(pgUsername);
        pgDataSource.setPassword(pgPassword);
        pgDataSource.setDriverClassName("org.postgresql.Driver");
        pgDataSource.setMaximumPoolSize(5);
        pgDataSource.setMinimumIdle(1);
        pgDataSource.setIdleTimeout(300000);
        pgDataSource.setMaxLifetime(600000);
        pgDataSource.setConnectionTimeout(10000);
        return new JdbcTemplate(pgDataSource);
    }

    @PreDestroy
    public void destroy() {
        if (pgDataSource != null && !pgDataSource.isClosed()) {
            pgDataSource.close();
        }
    }
}