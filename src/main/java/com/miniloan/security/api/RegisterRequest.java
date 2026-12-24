package com.miniloan.security.api;

import com.miniloan.security.api.validation.MaxUtf8Bytes;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Size(max = 120) String fullName,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 32) String phoneNumber,
        @NotBlank @Size(min = 8) @MaxUtf8Bytes(value = 72) String password
) {}
