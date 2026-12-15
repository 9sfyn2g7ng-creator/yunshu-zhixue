package com.yunshu.zhixue.common.security;

import com.yunshu.zhixue.common.error.ApiErrorWriter;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.modules.identity.entity.AdminUser;
import com.yunshu.zhixue.modules.identity.entity.Student;
import com.yunshu.zhixue.modules.identity.mapper.AdminUserMapper;
import com.yunshu.zhixue.modules.identity.mapper.StudentMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

/**
 * 解析 Bearer Access Token，并每次请求校验账号状态（禁用 / 注销立即失效）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final StudentMapper studentMapper;
    private final AdminUserMapper adminUserMapper;
    private final ApiErrorWriter errorWriter;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = header.substring("Bearer ".length()).trim();
        TokenPayload payload;
        try {
            payload = jwtService.parseAnyAccessToken(token);
        } catch (BusinessException ex) {
            // 无效 token 不阻断公开接口；受保护接口会由 Security 返回 401。
            filterChain.doFilter(request, response);
            return;
        }

        if (JwtService.SCOPE_STUDENT.equals(payload.scope())) {
            Student student = studentMapper.selectById(payload.userId());
            if (student == null) {
                filterChain.doFilter(request, response);
                return;
            }
            if (!"active".equals(student.getStatus())) {
                errorWriter.write(response, HttpStatus.FORBIDDEN.value(),
                        ErrorCode.AUTH_ACCOUNT_DISABLED, "账号已被禁用或注销");
                return;
            }
            authenticate(new AuthPrincipal(student.getId(), JwtService.SCOPE_STUDENT,
                    JwtService.SCOPE_STUDENT, student.getNickname()),
                    List.of(new SimpleGrantedAuthority("ROLE_STUDENT")));
        } else {
            AdminUser admin = adminUserMapper.selectById(payload.userId());
            if (admin == null) {
                filterChain.doFilter(request, response);
                return;
            }
            if (!"active".equals(admin.getStatus())) {
                errorWriter.write(response, HttpStatus.FORBIDDEN.value(),
                        ErrorCode.ADMIN_ACCOUNT_DISABLED, "后台账号已被停用");
                return;
            }
            List<SimpleGrantedAuthority> authorities = List.of(
                    new SimpleGrantedAuthority("ROLE_ADMIN"),
                    new SimpleGrantedAuthority("ROLE_ADMIN_" + admin.getRole().toUpperCase(Locale.ROOT)));
            authenticate(new AuthPrincipal(admin.getId(), JwtService.SCOPE_ADMIN,
                    admin.getRole(), admin.getName()), authorities);
        }

        filterChain.doFilter(request, response);
    }

    private void authenticate(AuthPrincipal principal, List<SimpleGrantedAuthority> authorities) {
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(principal, null, authorities);
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
    }
}