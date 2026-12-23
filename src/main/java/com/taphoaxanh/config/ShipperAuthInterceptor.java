package com.taphoaxanh.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class ShipperAuthInterceptor implements HandlerInterceptor {

    public static final String SHIPPER_SESSION_KEY = "SHIPPER_LOGGED_IN_ID";
    public static final String SHIPPER_NAME_SESSION_KEY = "SHIPPER_LOGGED_IN_NAME";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (request.getSession(false) != null
                && request.getSession(false).getAttribute(SHIPPER_SESSION_KEY) != null) {
            return true;
        }
        response.sendRedirect("/shipper/login");
        return false;
    }
}
