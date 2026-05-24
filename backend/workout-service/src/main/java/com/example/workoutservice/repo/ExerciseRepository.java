package com.example.workoutservice.repo;

import com.example.workoutservice.domain.Exercise;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ExerciseRepository extends JpaRepository<Exercise, Long> {

    @Query(
            "select e from Exercise e where "
                    + "(:approved is null or e.approved = :approved) and "
                    + "(:search = '' or lower(e.name) like lower(concat('%', :search, '%'))) "
                    + "order by e.updatedAt desc")
    List<Exercise> search(@Param("approved") Boolean approved, @Param("search") String search);
}
