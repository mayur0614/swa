package com.swa.workalloc.security;

import com.swa.workalloc.common.ApiError;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

/** Makes 401 and 403 produced by the security filter use the standard error JSON. */
@Component
public class JsonErrorHandlers {

    private final ObjectMapper mapper;

    public JsonErrorHandlers(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public AuthenticationEntryPoint entryPoint() {
        return (req, res, ex) -> write(req, res, HttpStatus.UNAUTHORIZED, "Please log in again.");
    }

    public AccessDeniedHandler accessDeniedHandler() {
        return (req, res, ex) -> write(req, res, HttpStatus.FORBIDDEN, "You are not allowed to do this.");
    }

    private void write(HttpServletRequest req, HttpServletResponse res, HttpStatus status, String message)
            throws IOException {
        res.setStatus(status.value());
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        mapper.writeValue(res.getOutputStream(),
                new ApiError(Instant.now(), status.value(), message, req.getRequestURI()));
    }
}
