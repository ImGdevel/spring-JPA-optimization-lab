package com.study.base.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PostListDTO {
    private Long id;
    private String username;
    private String title;
    private String content;
    private LocalDateTime createdAt;
    private Integer commentCount;
}
