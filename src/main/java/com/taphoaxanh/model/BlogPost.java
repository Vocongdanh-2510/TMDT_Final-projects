package com.taphoaxanh.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "blog_posts")
public class BlogPost {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, unique = true, length = 220)
    private String slug;

    @Column(nullable = false, length = 60)
    private String category;

    @Column(length = 200)
    private String tags;

    @Column(length = 400)
    private String excerpt;

    @Column(nullable = false, length = 4000)
    private String content;

    @Column(length = 20)
    private String coverEmoji = "📰";

    @Column(nullable = false)
    private long viewCount = 0;

    @Column(nullable = false)
    private LocalDateTime publishedAt = LocalDateTime.now();

    public BlogPost() {
    }

    public BlogPost(String title, String slug, String category, String tags,
                    String excerpt, String content, String coverEmoji) {
        this.title = title;
        this.slug = slug;
        this.category = category;
        this.tags = tags;
        this.excerpt = excerpt;
        this.content = content;
        this.coverEmoji = coverEmoji;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getSlug() {
        return slug;
    }

    public String getCategory() {
        return category;
    }

    public String getTags() {
        return tags;
    }

    public String getExcerpt() {
        return excerpt;
    }

    public String getContent() {
        return content;
    }

    public String getCoverEmoji() {
        return coverEmoji;
    }

    public long getViewCount() {
        return viewCount;
    }

    public void setViewCount(long viewCount) {
        this.viewCount = viewCount;
    }

    public LocalDateTime getPublishedAt() {
        return publishedAt;
    }
}
