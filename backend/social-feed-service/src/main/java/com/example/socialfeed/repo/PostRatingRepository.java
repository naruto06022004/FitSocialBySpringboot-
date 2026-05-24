package com.example.socialfeed.repo;

import com.example.socialfeed.domain.PostRating;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PostRatingRepository extends JpaRepository<PostRating, Long> {

    Optional<PostRating> findByPost_IdAndVoterExternalId(Long postId, String voterExternalId);

    @Modifying
    @Query("delete from PostRating r where r.post.id = :postId")
    void deleteByPost_Id(@Param("postId") Long postId);

    @Query("select coalesce(avg(r.stars), 0.0), count(r) from PostRating r where r.post.id = :postId")
    Object[] avgStarsAndCount(@Param("postId") Long postId);
}
