package com.study.concurrency.config;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.orm.jpa.HibernatePropertiesCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * JPA 설정
 * QueryCountInterceptor를 Hibernate에 등록하여 쿼리 추적을 활성화합니다
 */
@Configuration
@RequiredArgsConstructor
public class JpaConfig {

    private final QueryCountInterceptor queryCountInterceptor;

    @Bean
    public HibernatePropertiesCustomizer hibernatePropertiesCustomizer() {
        return hibernateProperties ->
            hibernateProperties.put("hibernate.session_factory.statement_inspector", queryCountInterceptor);
    }
}
