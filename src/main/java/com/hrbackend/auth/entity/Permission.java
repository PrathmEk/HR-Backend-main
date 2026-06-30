package com.hrbackend.auth.entity;

/**
 * Fine-grained permissions that can be mapped to roles.
 * Used with @PreAuthorize("hasAuthority('PERMISSION_NAME')") on endpoints.
 */
public enum Permission {

    // Employee permissions
    CREATE_EMPLOYEE("employee:create"),
    VIEW_EMPLOYEE("employee:view"),
    UPDATE_EMPLOYEE("employee:update"),
    DELETE_EMPLOYEE("employee:delete"),

    // Attendance permissions
    MARK_ATTENDANCE("attendance:mark"),
    VIEW_ATTENDANCE("attendance:view"),

    // Leave permissions
    APPLY_LEAVE("leave:apply"),
    VIEW_LEAVE("leave:view"),
    APPROVE_LEAVE("leave:approve"),

    // Payroll permissions
    RUN_PAYROLL("payroll:run"),
    VIEW_PAYROLL("payroll:view"),

    // Notification permissions
    SEND_NOTIFICATION("notification:send"),
    VIEW_LOGS("notification:view_logs");

    private final String code;

    Permission(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
