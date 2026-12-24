package com.krikbuzz.dto.response;

import com.krikbuzz.entity.User;

// passwordHash jaan-boojh kar yahan nahi hai
public record UserResponse(Long id, String email, String name, String role) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getName(), user.getRole());
    }
}
