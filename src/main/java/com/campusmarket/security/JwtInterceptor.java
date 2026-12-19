package com.campusmarket.security;

import com.campusmarket.common.ResultCode;
import com.campusmarket.common.exception.BusinessException;
import io.jsonwebtoken.Claims;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * 登录拦截器
 */
@Slf4j
@Component
public class JwtInterceptor implements HandlerInterceptor {

    private static final String HEADER = "Authorization";
    private static final String PREFIX = "Bearer ";

    private final JwtUtil jwtUtil;

    public JwtInterceptor(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod)) {
            return true;
        }
        // 1. 尝试解析 token: 只要能解析就写入用户上下文 (公开接口带 token 也能识别身份)
        String token = request.getHeader(HEADER);
        if (StringUtils.hasText(token) && token.startsWith(PREFIX)) {
            try {
                Claims claims = jwtUtil.parseToken(token.substring(PREFIX.length()));
                UserContext.setUserId(Long.valueOf(claims.getSubject()));
            } catch (Exception e) {
                log.warn("JWT 解析失败: {}", e.getMessage());
            }
        }
        // 2. 标记了 @PublicApi 的接口直接放行
        HandlerMethod handlerMethod = (HandlerMethod) handler;
        boolean isPublic = handlerMethod.hasMethodAnnotation(PublicApi.class)
                || handlerMethod.getBeanType().isAnnotationPresent(PublicApi.class);
        if (isPublic) {
            return true;
        }
        // 3. 其余接口必须登录
        if (UserContext.getUserId() == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }
}
