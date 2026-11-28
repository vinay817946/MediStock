package com.medistock.medistock.dto;
import jakarta.validation.constraints.NotBlank;
public record UserRoleUpdateRequest(@NotBlank String role) {}
