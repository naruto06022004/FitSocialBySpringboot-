package com.example.socialfeed.repo;

import com.example.socialfeed.domain.FeedPost;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FeedPostRepository extends JpaRepository<FeedPost, Long> {

    List<FeedPost> findAllByOrderByCreatedAtDesc();

    List<FeedPost> findAllByKindOrderByCreatedAtDesc(String kind);
}
