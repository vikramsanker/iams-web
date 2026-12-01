package com.iams.security;

import com.iams.repo.AppUserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/** Sends users with a temporary password to the change-password page before anything else. */
@Component
public class ForcePasswordChangeInterceptor implements HandlerInterceptor {

    static final String CHANGE_PATH = "/account/password";

    private final CurrentUser currentUser;
    private final AppUserRepository users;

    public ForcePasswordChangeInterceptor(CurrentUser currentUser, AppUserRepository users) {
        this.currentUser = currentUser;
        this.users = users;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (path.equals(CHANGE_PATH)) {
            return true;
        }
        boolean mustChange = currentUser.principal()
                .flatMap(p -> users.findById(p.getUserId()))
                .map(u -> u.isMustChangePassword())
                .orElse(false);
        if (mustChange) {
            response.sendRedirect(request.getContextPath() + CHANGE_PATH);
            return false;
        }
        return true;
    }
}
