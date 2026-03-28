package com.clipping.repository;

import com.clipping.model.entity.PlatformAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PlatformAccountRepository extends JpaRepository<PlatformAccount, Long> {
    List<PlatformAccount> findByUserId(Long userId);
    List<PlatformAccount> findByUserIdAndPlatform(Long userId, String platform);
    List<PlatformAccount> findByStatus(String status);
}
