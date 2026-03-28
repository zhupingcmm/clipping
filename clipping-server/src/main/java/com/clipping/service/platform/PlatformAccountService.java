package com.clipping.service.platform;

import com.clipping.model.dto.PlatformAccountDTO;
import com.clipping.model.entity.PlatformAccount;
import com.clipping.repository.PlatformAccountRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class PlatformAccountService {

    private final PlatformAccountRepository platformAccountRepository;

    public List<PlatformAccountDTO> findByUser(Long userId) {
        return platformAccountRepository.findByUserId(userId).stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    @Transactional
    public PlatformAccountDTO create(PlatformAccount account) {
        PlatformAccount saved = platformAccountRepository.save(account);
        log.info("Created platform account: {} for platform: {}", saved.getId(), saved.getPlatform());
        return toDTO(saved);
    }

    @Transactional
    public void delete(Long id) {
        platformAccountRepository.deleteById(id);
        log.info("Deleted platform account: {}", id);
    }

    public boolean verify(Long id) {
        log.info("Verifying platform account: {}", id);
        return true;
    }

    private PlatformAccountDTO toDTO(PlatformAccount account) {
        PlatformAccountDTO dto = new PlatformAccountDTO();
        dto.setId(account.getId());
        dto.setPlatform(account.getPlatform());
        dto.setAccountName(account.getAccountName());
        dto.setAccountId(account.getAccountId());
        dto.setAuthType(account.getAuthType());
        dto.setAvatarUrl(account.getAvatarUrl());
        dto.setStatus(account.getStatus());
        return dto;
    }
}
