package tn.bdn.dto.response;

import tn.bdn.entity.UserRole;

public record AuthResponse(String accessToken, String tokenType, UserRole role, String email) {}
