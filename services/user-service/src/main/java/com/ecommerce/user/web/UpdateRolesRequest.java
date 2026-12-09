package com.ecommerce.user.web;

import com.ecommerce.user.domain.Role;
import jakarta.validation.constraints.NotEmpty;

import java.util.Set;

public record UpdateRolesRequest(@NotEmpty Set<Role> roles) {}
