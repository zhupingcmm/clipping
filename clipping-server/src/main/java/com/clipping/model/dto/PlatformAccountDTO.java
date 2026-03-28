package com.clipping.model.dto;

import com.clipping.model.enums.AccountStatus;
import com.clipping.model.enums.AuthType;
import com.clipping.model.enums.Platform;
import lombok.Data;

@Data
public class PlatformAccountDTO {
    private Long id;
    private Platform platform;
    private String accountName;
    private String accountId;
    private AuthType authType;
    private String avatarUrl;
    private AccountStatus status;
}
