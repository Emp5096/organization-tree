package com.example.organizationtree.security;

import com.example.organizationtree.domain.AppUser;
import com.example.organizationtree.mapper.AppUserMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 仅用于 Demo：用 X-User-Id 模拟网关/JWT 已解析出的登录用户。
 * 真实系统应验证 JWT 签名、有效期、issuer、audience 等信息。
 */
@Component
public class DemoHeaderAuthenticationFilter extends OncePerRequestFilter {

    public static final String USER_HEADER = "X-User-Id";

    private final AppUserMapper appUserMapper;

    public DemoHeaderAuthenticationFilter(AppUserMapper appUserMapper) {
        this.appUserMapper = appUserMapper;
    }

    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain
    ) throws ServletException, IOException {
        String userHeader = request.getHeader(USER_HEADER);
        if (userHeader != null && !userHeader.isBlank()) {
            Long userId;
            try {
                userId = Long.valueOf(userHeader);
            } catch (NumberFormatException exception) {
                writeUnauthorized(response, "X-User-Id 必须是数字");
                return;
            }

            AppUser user = appUserMapper.selectActiveById(userId);
            if (user == null) {
                writeUnauthorized(response, "用户不存在或已停用");
                return;
            }

            LoginUser principal = new LoginUser(
                user.getUserId(),
                user.getUsername(),
                user.getBankId()
            );
            UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                    principal,
                    null,
                    List.of(new SimpleGrantedAuthority("REPORT_QUERY"))
                );

            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(authentication);
            SecurityContextHolder.setContext(context);
        }

        filterChain.doFilter(request, response);
    }

    private void writeUnauthorized(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":401,\"message\":\"" + message + "\"}");
    }
}
