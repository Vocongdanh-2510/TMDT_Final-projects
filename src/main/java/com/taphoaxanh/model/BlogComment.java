package com.taphoaxanh.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "blog_comments")
public class BlogComment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "post_id", nullable = false)
    private BlogPost post;

    @Column(nullable = false, length = 120)
    private String authorName;

    @Column(nullable = false, length = 800)
    private String content;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public BlogComment() {
    }

    public BlogComment(BlogPost post, String authorName, String content) {
        this.post = post;
        this.authorName = authorName;
        this.content = content;
    }

    public Long getId() {
        return id;
    }

    public BlogPost getPost() {
        return post;
    }

    public String getAuthorName() {
        return authorName;
    }

    public String getContent() {
        return content;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
