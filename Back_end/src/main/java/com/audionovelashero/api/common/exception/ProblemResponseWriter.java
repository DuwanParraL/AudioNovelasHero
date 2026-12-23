package com.audionovelashero.api.common.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import tools.jackson.databind.json.JsonMapper;

public class ProblemResponseWriter {

    private final JsonMapper jsonMapper;

    public ProblemResponseWriter(JsonMapper jsonMapper) {
        this.jsonMapper = Objects.requireNonNull(jsonMapper, "jsonMapper must not be null");
    }

    public void write(
            HttpServletRequest request,
            HttpServletResponse response,
            HttpStatus status,
            String errorCode,
            String title,
            String detail
    ) throws IOException {
        write(request, response, status, errorCode, title, detail, Map.of(), Map.of());
    }

    public void write(
            HttpServletRequest request,
            HttpServletResponse response,
            HttpStatus status,
            String errorCode,
            String title,
            String detail,
            Map<String, Object> extraProperties,
            Map<String, String> extraHeaders
    ) throws IOException {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(URI.create(GlobalExceptionHandler.PROBLEM_TYPE_BASE_URI + errorCode));
        problem.setTitle(title);

        if (request != null) {
            String requestUri = request.getRequestURI();
            if (requestUri != null && !requestUri.isBlank()) {
                problem.setInstance(URI.create(requestUri));
            }
        }

        problem.setProperty("timestamp", Instant.now());

        if (extraProperties != null) {
            for (Map.Entry<String, Object> entry : extraProperties.entrySet()) {
                if (entry.getKey() != null && entry.getValue() != null) {
                    problem.setProperty(entry.getKey(), entry.getValue());
                }
            }
        }

        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());

        if (extraHeaders != null) {
            for (Map.Entry<String, String> header : extraHeaders.entrySet()) {
                if (header.getKey() != null && header.getValue() != null) {
                    response.setHeader(header.getKey(), header.getValue());
                }
            }
        }

        jsonMapper.writeValue(response.getOutputStream(), problem);
    }
}
