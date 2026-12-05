package com.zhima.common;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

/**
 * JWT认证过滤器
 * 拦截需要认证的请求，验证JWT Token有效性
 */
@Slf4j
@Component
@Order(1)
@RequiredArgsConstructor
public class JwtAuthFilter implements Filter {

    private final JwtUtil jwtUtil;

    /**
     * 不需要认证的路径白名单
     * 仅注册、登录接口，以及静态资源路径
     */
    private static final List<String> WHITE_LIST = Arrays.asList(
            "/api/user/register",
            "/api/user/login",
            "/static/",
            "/index.html",
            "/favicon.ico"
    );

    @Override
    public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse,
                         FilterChain filterChain) throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) servletRequest;
        HttpServletResponse response = (HttpServletResponse) servletResponse;

        String path = request.getRequestURI();

        // OPTIONS 请求放行（处理跨域预检请求）
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }

        // 白名单路径放行（直接通过，无需验证Token）
        if (isWhiteListed(path)) {
            filterChain.doFilter(request, response);
            return;
        }

        // 从请求头获取Token（Authorization: Bearer xxx）
        String token = extractToken(request);
        if (token == null || !jwtUtil.validateToken(token)) {
            response.setStatus(401);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":401,\"msg\":\"未登录或Token已过期\"}");
            return;
        }

        // 将用户信息放入请求属性，供Controller使用
        request.setAttribute("userId", jwtUtil.getUserIdFromToken(token));
        request.setAttribute("username", jwtUtil.getUsernameFromToken(token));

        filterChain.doFilter(request, response);
    }

    /**
     * 从请求头提取Token
     */
    private String extractToken(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }

    /**
     * 判断路径是否在白名单中
     */
    private boolean isWhiteListed(String path) {
        // 根路径放行（前端入口）
        if ("/".equals(path)) {
            return true;
        }
        // 静态资源放行
        if (path.startsWith("/static/") || path.endsWith(".html") ||
                path.endsWith(".js") || path.endsWith(".css") ||
                path.endsWith(".ico") || path.endsWith(".png") ||
                path.endsWith(".svg") || path.endsWith(".jpg") ||
                path.endsWith(".woff") || path.endsWith(".woff2") ||
                path.endsWith(".ttf") || path.endsWith(".map")) {
            return true;
        }
        return WHITE_LIST.stream().anyMatch(path::startsWith);
    }
}