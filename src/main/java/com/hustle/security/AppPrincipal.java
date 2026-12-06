package com.hustle.security;

import com.hustle.model.Role;
import java.util.UUID;

public record AppPrincipal(UUID id, String email, Role role) {
}
