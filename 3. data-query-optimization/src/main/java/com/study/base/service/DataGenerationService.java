package com.study.base.service;

import com.study.base.entity.Comment;
import com.study.base.entity.CommentFile;
import com.study.base.entity.Post;
import com.study.base.entity.PostFile;
import com.study.base.entity.User;
import com.study.base.repository.CommentFileRepository;
import com.study.base.repository.CommentRepository;
import com.study.base.repository.PostFileRepository;
import com.study.base.repository.PostRepository;
import com.study.base.repository.UserRepository;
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
    private final PostFileRepository postFileRepository;
    private final CommentFileRepository commentFileRepository;
    private final Random random = new Random();

    @Transactional
    public void generateLargeDataSet() {
        log.info("대용량 테스트 데이터 생성 시작");

        long startTime = System.currentTimeMillis();

        List<User> users = generateUsers(1000);
        log.info("사용자 1,000명 생성 완료");

        List<Post> posts = generatePosts(users, 10000);
        log.info("게시글 10,000개 생성 완료");

        generatePostFiles(posts, 20000);
        log.info("게시글 파일 20,000개 생성 완료");

        List<Comment> comments = generateComments(users, posts, 50000);
        log.info("댓글 50,000개 생성 완료");

        generateCommentFiles(comments, 25000);
        log.info("댓글 파일 25,000개 생성 완료");

        long endTime = System.currentTimeMillis();
        log.info("테스트 데이터 생성 완료: {}ms", endTime - startTime);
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

    private List<Post> generatePosts(List<User> users, int count) {
        List<Post> posts = new ArrayList<>();
        
        for (int i = 1; i <= count; i++) {
            User randomUser = users.get(random.nextInt(users.size()));
            
            Post post = Post.builder()
                    .user(randomUser)
                    .title(generateTitle(i))
                    .content(generateLongText("게시글 내용", 500, 2000))
                    .createdAt(LocalDateTime.now().minusDays(random.nextInt(365)))
                    .build();
            posts.add(post);
            
            if (i % 100 == 0) {
                postRepository.saveAll(posts);
                posts.clear();
                log.info("게시글 {}개 저장 완료", i);
            }
        }
        
        if (!posts.isEmpty()) {
            postRepository.saveAll(posts);
        }
        
        return postRepository.findAll();
    }

    private List<Comment> generateComments(List<User> users, List<Post> posts, int count) {
        List<Comment> comments = new ArrayList<>();

        for (int i = 1; i <= count; i++) {
            User randomUser = users.get(random.nextInt(users.size()));
            Post randomPost = posts.get(random.nextInt(posts.size()));

            Comment comment = Comment.builder()
                    .user(randomUser)
                    .post(randomPost)
                    .content(generateLongText("댓글 내용", 50, 500))
                    .createdAt(LocalDateTime.now().minusDays(random.nextInt(365)))
                    .build();
            comments.add(comment);

            if (i % 100 == 0) {
                commentRepository.saveAll(comments);
                comments.clear();
                log.info("댓글 {}개 저장 완료", i);
            }
        }

        if (!comments.isEmpty()) {
            commentRepository.saveAll(comments);
        }

        return commentRepository.findAll();
    }

    private void generatePostFiles(List<Post> posts, int count) {
        List<PostFile> files = new ArrayList<>();
        String[] fileTypes = {"image/jpeg", "image/png", "application/pdf", "text/plain", "application/zip"};
        String[] fileExtensions = {".jpg", ".png", ".pdf", ".txt", ".zip"};

        for (int i = 1; i <= count; i++) {
            Post randomPost = posts.get(random.nextInt(posts.size()));
            int typeIndex = random.nextInt(fileTypes.length);

            PostFile file = PostFile.builder()
                    .post(randomPost)
                    .fileName("post_file_" + i + fileExtensions[typeIndex])
                    .fileSize((long) (random.nextInt(10000) + 1000))
                    .fileType(fileTypes[typeIndex])
                    .uploadedAt(LocalDateTime.now().minusDays(random.nextInt(365)))
                    .build();
            files.add(file);

            if (i % 100 == 0) {
                postFileRepository.saveAll(files);
                files.clear();
                log.info("게시글 파일 {}개 저장 완료", i);
            }
        }

        if (!files.isEmpty()) {
            postFileRepository.saveAll(files);
        }
    }

    private void generateCommentFiles(List<Comment> comments, int count) {
        List<CommentFile> files = new ArrayList<>();
        String[] fileTypes = {"image/jpeg", "image/png", "application/pdf", "text/plain"};
        String[] fileExtensions = {".jpg", ".png", ".pdf", ".txt"};

        for (int i = 1; i <= count; i++) {
            Comment randomComment = comments.get(random.nextInt(comments.size()));
            int typeIndex = random.nextInt(fileTypes.length);

            CommentFile file = CommentFile.builder()
                    .comment(randomComment)
                    .fileName("comment_file_" + i + fileExtensions[typeIndex])
                    .fileSize((long) (random.nextInt(5000) + 500))
                    .fileType(fileTypes[typeIndex])
                    .uploadedAt(LocalDateTime.now().minusDays(random.nextInt(365)))
                    .build();
            files.add(file);

            if (i % 100 == 0) {
                commentFileRepository.saveAll(files);
                files.clear();
                log.info("댓글 파일 {}개 저장 완료", i);
            }
        }

        if (!files.isEmpty()) {
            commentFileRepository.saveAll(files);
        }
    }

    private String generateTitle(int index) {
        String[] subjects = {
            "Spring Boot", "JPA", "데이터베이스 최적화", "N+1 문제", "성능 튜닝",
            "마이크로서비스", "클라우드 아키텍처", "DevOps", "테스트 전략", "코드 리뷰"
        };
        
        String[] actions = {
            "완벽 가이드", "실무 적용기", "성능 개선 사례", "트러블슈팅", "베스트 프랙티스",
            "심화 학습", "실전 프로젝트", "성능 분석", "최적화 방법", "장애 대응"
        };
        
        String subject = subjects[random.nextInt(subjects.length)];
        String action = actions[random.nextInt(actions.length)];
        
        return String.format("[%05d] %s %s - 상세한 설명과 실무 경험을 바탕으로 한 깊이 있는 분석", index, subject, action);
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
        postFileRepository.deleteAll();
        commentFileRepository.deleteAll();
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

    public long getPostFileCount() {
        return postFileRepository.count();
    }

    public long getCommentFileCount() {
        return commentFileRepository.count();
    }
}