package com.example.admin.repo;

import com.example.admin.domain.AdminUserExtra;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface AdminUserExtraRepository extends JpaRepository<AdminUserExtra, Long> {
    List<AdminUserExtra> findByUserIdIn(Collection<Long> ids);
}
