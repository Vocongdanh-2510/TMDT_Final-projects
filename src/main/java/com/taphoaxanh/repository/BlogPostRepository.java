package com.taphoaxanh.repository;

import com.taphoaxanh.model.BlogPost;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BlogPostRepository extends JpaRepository<BlogPost, Long> {
    List<BlogPost> findAllByOrderByPublishedAtDesc();
    List<BlogPost> findByCategoryIgnoreCaseOrderByPublishedAtDesc(String category);
    Optional<BlogPost> findBySlug(String slug);
}
