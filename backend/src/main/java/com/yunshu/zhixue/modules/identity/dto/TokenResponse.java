package com.yunshu.zhixue.modules.identity.dto;

public record TokenResponse(String accessToken, String tokenType, long expiresIn) {
}