package com.clipping.controller;

import com.clipping.model.dto.PlatformAccountDTO;
import com.clipping.model.entity.PlatformAccount;
import com.clipping.service.platform.PlatformAccountService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/platform-accounts")
@RequiredArgsConstructor
public class PlatformAccountController {

    private final PlatformAccountService platformAccountService;

    @GetMapping
    public ResponseEntity<List<PlatformAccountDTO>> list() {
        Long userId = 1L; // TODO: get from security context
        List<PlatformAccountDTO> accounts = platformAccountService.findByUser(userId);
        return ResponseEntity.ok(accounts);
    }

    @PostMapping
    public ResponseEntity<PlatformAccountDTO> create(@RequestBody PlatformAccount account) {
        account.setUserId(1L); // TODO: get from security context
        PlatformAccountDTO saved = platformAccountService.create(account);
        return ResponseEntity.ok(saved);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        platformAccountService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/verify")
    public ResponseEntity<Map<String, Boolean>> verify(@PathVariable Long id) {
        boolean verified = platformAccountService.verify(id);
        return ResponseEntity.ok(Map.of("verified", verified));
    }
}
