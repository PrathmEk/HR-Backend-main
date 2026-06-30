package com.hrbackend.auth.entity;

import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Roles with mapped permissions.
 * Each role has a fixed set of permissions that are loaded as GrantedAuthority.
 *
 * ADMIN  → all permissions
 * MANAGER → view + approve + mark attendance
 * USER → basic self-service (view own, apply leave, mark attendance)
 */
public enum Role {

    USER(
            Set.of(
                    Permission.VIEW_EMPLOYEE,
                    Permission.MARK_ATTENDANCE,
                    Permission.VIEW_ATTENDANCE,
                    Permission.APPLY_LEAVE,
                    Permission.VIEW_LEAVE,
                    Permission.VIEW_PAYROLL
            )
    ),

    MANAGER(
            Set.of(
                    Permission.VIEW_EMPLOYEE,
                    Permission.UPDATE_EMPLOYEE,
                    Permission.MARK_ATTENDANCE,
                    Permission.VIEW_ATTENDANCE,
                    Permission.APPLY_LEAVE,
                    Permission.VIEW_LEAVE,
                    Permission.APPROVE_LEAVE,
                    Permission.VIEW_PAYROLL
            )
    ),

    ADMIN(
            Set.of(
                    Permission.CREATE_EMPLOYEE,
                    Permission.VIEW_EMPLOYEE,
                    Permission.UPDATE_EMPLOYEE,
                    Permission.DELETE_EMPLOYEE,
                    Permission.MARK_ATTENDANCE,
                    Permission.VIEW_ATTENDANCE,
                    Permission.APPLY_LEAVE,
                    Permission.VIEW_LEAVE,
                    Permission.APPROVE_LEAVE,
                    Permission.RUN_PAYROLL,
                    Permission.VIEW_PAYROLL,
                    Permission.SEND_NOTIFICATION,
                    Permission.VIEW_LOGS
            )
    );

    private final Set<Permission> permissions;

    Role(Set<Permission> permissions) {
        this.permissions = permissions;
    }

    public Set<Permission> getPermissions() {
        return permissions;
    }

    /**
     * Build the full list of GrantedAuthority for Spring Security.
     * Includes ROLE_xxx + all permission codes.
     */
    public List<SimpleGrantedAuthority> getAuthorities() {
        List<SimpleGrantedAuthority> authorities = permissions.stream()
                .map(p -> new SimpleGrantedAuthority(p.getCode()))
                .collect(Collectors.toList());

        // Also add the ROLE_ prefix authority for hasRole() checks
        authorities.add(new SimpleGrantedAuthority("ROLE_" + this.name()));

        return authorities;
    }
}
