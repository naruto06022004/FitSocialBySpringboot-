package com.example.socialfeed.repo;

import com.example.socialfeed.domain.FeedComment;
import com.example.socialfeed.domain.FeedPost;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface FeedCommentRepository extends JpaRepository<FeedComment, Long> {

    List<FeedComment> findByPostOrderByCreatedAtAsc(FeedPost post);

    @Modifying
    @Query("delete from FeedComment c where c.post.id = :postId")
    void deleteByPost_Id(@Param("postId") Long postId);
}
