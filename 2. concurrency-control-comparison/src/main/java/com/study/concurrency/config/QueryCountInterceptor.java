package com.study.concurrency.config;

import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.springframework.stereotype.Component;

/**
 * 데이터베이스 쿼리 실행을 추적하는 인터셉터
 * N+1 문제 감지 및 쿼리 최적화에 유용합니다
 */
@Component
public class QueryCountInterceptor implements StatementInspector {

    private static final ThreadLocal<QueryMetrics> queryMetrics = ThreadLocal.withInitial(QueryMetrics::new);

    @Override
    public String inspect(String sql) {
        QueryMetrics metrics = queryMetrics.get();
        metrics.incrementQueryCount();

        // 쿼리 타입별 카운트
        String sqlUpper = sql.trim().toUpperCase();
        if (sqlUpper.startsWith("SELECT")) {
            metrics.incrementSelectCount();
        } else if (sqlUpper.startsWith("INSERT")) {
            metrics.incrementInsertCount();
        } else if (sqlUpper.startsWith("UPDATE")) {
            metrics.incrementUpdateCount();
        } else if (sqlUpper.startsWith("DELETE")) {
            metrics.incrementDeleteCount();
        }

        return sql;
    }

    public static void startMeasurement() {
        queryMetrics.get().reset();
    }

    public static QueryMetrics getMetrics() {
        return queryMetrics.get();
    }

    public static void clear() {
        queryMetrics.remove();
    }

    /**
     * 쿼리 메트릭 데이터
     */
    public static class QueryMetrics {
        private int totalQueryCount = 0;
        private int selectCount = 0;
        private int insertCount = 0;
        private int updateCount = 0;
        private int deleteCount = 0;

        public void reset() {
            totalQueryCount = 0;
            selectCount = 0;
            insertCount = 0;
            updateCount = 0;
            deleteCount = 0;
        }

        public void incrementQueryCount() {
            totalQueryCount++;
        }

        public void incrementSelectCount() {
            selectCount++;
        }

        public void incrementInsertCount() {
            insertCount++;
        }

        public void incrementUpdateCount() {
            updateCount++;
        }

        public void incrementDeleteCount() {
            deleteCount++;
        }

        public int getTotalQueryCount() {
            return totalQueryCount;
        }

        public int getSelectCount() {
            return selectCount;
        }

        public int getInsertCount() {
            return insertCount;
        }

        public int getUpdateCount() {
            return updateCount;
        }

        public int getDeleteCount() {
            return deleteCount;
        }
    }
}
