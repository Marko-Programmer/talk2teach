package com.marko.talk2teach.security;

import com.marko.talk2teach.exception.ApiException;
import com.marko.talk2teach.exception.ErrorCode;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;

/**
 * BR-08: a user whose password was set by an admin must change it first.
 * Until then every request except these two paths gets 403 PASSWORD_CHANGE_REQUIRED.
 * Registered only inside the security chain (see SecurityConfig), not as a separate servlet filter.
 */
@RequiredArgsConstructor
public class PasswordChangeFilter extends OncePerRequestFilter {

    private static final Set<String> ALLOWED_PATHS = Set.of("/auth/me", "/auth/change-password");

    private final SecurityErrorHandler errorHandler;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        // Path without the "/api" context path, e.g. "/auth/me".
        String path = request.getRequestURI().substring(request.getContextPath().length());

        if (authentication != null
                && authentication.getPrincipal() instanceof CurrentUser me
                && me.mustChangePassword()
                && !ALLOWED_PATHS.contains(path)) {
            errorHandler.sendError(request, response,
                    new ApiException(ErrorCode.PASSWORD_CHANGE_REQUIRED, "BR-08: change your password first"));
            return;
        }
        chain.doFilter(request, response);
    }
}
