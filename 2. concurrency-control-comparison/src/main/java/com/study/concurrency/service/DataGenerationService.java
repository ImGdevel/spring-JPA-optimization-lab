package com.study.concurrency.service;

import com.study.concurrency.entity.Comment;
import com.study.concurrency.entity.Post;
import com.study.concurrency.entity.User;
import com.study.concurrency.repository.CommentRepository;
import com.study.concurrency.repository.PostRepository;
import com.study.concurrency.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Service
@RequiredArgsConstructor
@Slf4j
public class DataGenerationService {

    private final UserRepository userRepository;
    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final Random random = new Random();

    /**
     * 동시성 테스트용 데이터 생성
     * - 사용자: 1000명 (동시 요청을 시뮬레이션)
     */
    @Transactional
    public void generateLargeDataSet() {
        log.info("=== 동시성 테스트용 사용자 데이터 생성 시작 ===");

        long startTime = System.currentTimeMillis();

        // 동시 요청을 시뮬레이션할 사용자들
        generateUsers(1000);
        log.info("사용자 1,000명 생성 완료");

        long endTime = System.currentTimeMillis();
        log.info("=== 테스트 데이터 생성 완료: {}ms ===", endTime - startTime);
        log.info("벤치마크 테스트는 이제 각 테스트 실행 시 동적으로 게시글을 생성합니다.");
    }

    private List<User> generateUsers(int count) {
        List<User> users = new ArrayList<>();
        
        for (int i = 1; i <= count; i++) {
            User user = User.builder()
                    .username("user" + String.format("%05d", i))
                    .password("password123")
                    .role("USER")
                    .bio(generateLongText("사용자 소개", 100, 300))
                    .build();
            users.add(user);
            
            if (i % 100 == 0) {
                userRepository.saveAll(users);
                users.clear();
                log.info("사용자 {}명 저장 완료", i);
            }
        }
        
        if (!users.isEmpty()) {
            userRepository.saveAll(users);
        }
        
        return userRepository.findAll();
    }

    private String generateLongText(String prefix, int minLength, int maxLength) {
        StringBuilder sb = new StringBuilder();
        sb.append(prefix).append(": ");
        
        String[] sentences = {
            "이 내용은 실무에서 자주 발생하는 문제들을 다루고 있습니다.",
            "성능 최적화는 애플리케이션의 핵심 요소 중 하나입니다.",
            "데이터베이스 쿼리 최적화는 매우 중요한 작업입니다.",
            "N+1 문제는 ORM 사용 시 가장 흔하게 발생하는 성능 이슈입니다.",
            "적절한 인덱스 설계는 쿼리 성능을 크게 향상시킵니다.",
            "캐싱 전략을 통해 불필요한 데이터베이스 접근을 줄일 수 있습니다.",
            "배치 처리는 대용량 데이터 처리에 효과적입니다.",
            "모니터링과 로깅을 통해 성능 병목 지점을 파악할 수 있습니다.",
            "코드 리뷰는 품질 향상과 지식 공유에 도움됩니다.",
            "테스트 자동화는 안정적인 배포를 위한 필수 요소입니다."
        };
        
        int targetLength = minLength + random.nextInt(maxLength - minLength);
        
        while (sb.length() < targetLength) {
            String sentence = sentences[random.nextInt(sentences.length)];
            sb.append(" ").append(sentence);
            
            if (random.nextBoolean()) {
                sb.append(" 또한 이러한 접근 방식은 확장성과 유지보수성을 고려할 때 매우 효과적입니다.");
            }
            
            if (random.nextInt(5) == 0) {
                sb.append("\n\n");
            }
        }
        
        return sb.toString();
    }

    public void clearAllData() {
        commentRepository.deleteAll();
        postRepository.deleteAll();
        userRepository.deleteAll();
        log.info("모든 테스트 데이터 삭제 완료");
    }

    public long getUserCount() {
        return userRepository.count();
    }

    public long getPostCount() {
        return postRepository.count();
    }

    public long getCommentCount() {
        return commentRepository.count();
    }

    @Transactional
    public Post createTestPost() {
        // 테스트에 사용할 기본 사용자 조회 또는 생성
        User user = userRepository.findById(1L).orElseGet(() -> {
            User newUser = User.builder()
                    .username("testuser001")
                    .password("password")
                    .role("USER")
                    .build();
            return userRepository.save(newUser);
        });

        // 새로운 게시글 생성
        Post post = Post.builder()
                .user(user)
                .title("동시성 테스트용 게시글")
                .content("이 게시글은 동시성 테스트를 위해 동적으로 생성되었습니다.")
                .createdAt(LocalDateTime.now())
                .build();

        return postRepository.save(post);
    }
}
