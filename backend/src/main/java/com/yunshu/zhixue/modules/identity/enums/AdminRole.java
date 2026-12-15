package com.yunshu.zhixue.modules.identity.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.Optional;

/**
 * 固定三角色，不建权限表。
 */
@Getter
@RequiredArgsConstructor
public enum AdminRole {

    SUPER_ADMIN("super_admin", "超级管理员"),
    CONTENT_OPERATOR("content_operator", "内容运营"),
    CUSTOMER_SERVICE("customer_service", "客服");

    private final String value;
    private final String label;

    public static Optional<AdminRole> fromValue(String value) {
        if (value == null) {
            return Optional.empty();
        }
        return Arrays.stream(values())
                .filter(role -> role.value.equals(value))
                .findFirst();
    }

    public static boolean isValid(String value) {
        return fromValue(value).isPresent();
    }
}