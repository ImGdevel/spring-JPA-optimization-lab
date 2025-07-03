package com.study.concurrency.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PostWithCommentsDTO {
    private Long id;
    private String username;
    private String title;
    private String content;
    private LocalDateTime createdAt;
    private int commentCount;
    private List<CommentDTO> comments;
}