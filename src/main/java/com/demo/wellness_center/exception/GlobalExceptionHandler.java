package com.demo.wellness_center.exception;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.RedisSystemException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;


@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    public static class ResourceNotFoundException extends RuntimeException {
        public ResourceNotFoundException(String m) { super(m); }
    }

    public static class DuplicateResourceException extends RuntimeException {
        public DuplicateResourceException(String m) { super(m); }
    }

    public static class InvalidOperationException extends RuntimeException {
        public InvalidOperationException(String m) { super(m); }
    }

    public static class UnauthorizedException extends RuntimeException {
        public UnauthorizedException(String m) { super(m); }
    }

    public static class ExternalServiceException extends RuntimeException{
        public ExternalServiceException(String m){ super(m); }
    }

    public static class ForbiddenException extends RuntimeException {
        public ForbiddenException(String m) { super(m); }
    }

    public static class TooManyRequestsException extends RuntimeException {
        public TooManyRequestsException(String m) { super(m); }
    }
    public static Map<String, Object> errorBody(int status, String message, String path) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("timestamp", LocalDateTime.now());
        m.put("status", status);
        m.put("error", HttpStatus.valueOf(status).getReasonPhrase());
        m.put("message", message);
        m.put("path", path);
        m.put("traceId", MDC.get("traceId"));
        return m;
    }

    /** For code that runs outside controllers (security entry points, servlet filters). */
    public static void writeJson(ObjectMapper mapper, HttpServletRequest req, HttpServletResponse res,
                                 int status, String message) throws IOException {
        res.setStatus(status);
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setCharacterEncoding("UTF-8");
        mapper.writeValue(res.getWriter(), errorBody(status, message, req.getRequestURI()));
    }

    // ================= 404 / 409 =================

    @ExceptionHandler(ResourceNotFoundException.class)
    ResponseEntity<Map<String, Object>> notFound(ResourceNotFoundException e, HttpServletRequest req) {
        return body(HttpStatus.NOT_FOUND, e.getMessage(), req);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<Map<String, Object>> noRoute(NoResourceFoundException e, HttpServletRequest req) {
        return body(HttpStatus.NOT_FOUND, "Resource not found", req);
    }

    @ExceptionHandler(DuplicateResourceException.class)
    ResponseEntity<Map<String, Object>> duplicate(DuplicateResourceException e, HttpServletRequest req) {
        return body(HttpStatus.CONFLICT, e.getMessage(), req);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<Map<String, Object>> integrity(DataIntegrityViolationException e, HttpServletRequest req) {
        log.warn("Data integrity violation: {}", e.getClass().getSimpleName());   // message can contain user data
        return body(HttpStatus.CONFLICT, "Duplicate or invalid data", req);
    }

    // optimistic / pessimistic lock failures, deadlocks, lock timeouts
    @ExceptionHandler(ConcurrencyFailureException.class)
    ResponseEntity<Map<String, Object>> concurrency(ConcurrencyFailureException e, HttpServletRequest req) {
        log.warn("Concurrency conflict: {}", e.getClass().getSimpleName());
        return body(HttpStatus.CONFLICT, "This record was just changed by someone else. Please try again", req);
    }

    // ================= 400 =================

    @ExceptionHandler(InvalidOperationException.class)
    ResponseEntity<Map<String, Object>> invalid(InvalidOperationException e, HttpServletRequest req) {
        return body(HttpStatus.BAD_REQUEST, e.getMessage(), req);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<Map<String, Object>> illegalArgument(IllegalArgumentException e, HttpServletRequest req) {
        log.debug("Illegal argument: {}", e.getMessage());
        return body(HttpStatus.BAD_REQUEST, "Invalid request", req);   // internal message is not exposed
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Map<String, Object>> validation(MethodArgumentNotValidException e, HttpServletRequest req) {
        String msg = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + ": " + f.getDefaultMessage())
                .reduce((a, b) -> a + "; " + b).orElse("Validation failed");
        return body(HttpStatus.BAD_REQUEST, msg, req);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    ResponseEntity<Map<String, Object>> constraint(ConstraintViolationException e, HttpServletRequest req) {
        return body(HttpStatus.BAD_REQUEST, "Validation failed", req);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<Map<String, Object>> unreadable(HttpMessageNotReadableException e, HttpServletRequest req) {
        return body(HttpStatus.BAD_REQUEST, "Malformed request body", req);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<Map<String, Object>> badParam(MethodArgumentTypeMismatchException e, HttpServletRequest req) {
        return body(HttpStatus.BAD_REQUEST, "Invalid value for parameter '" + e.getName() + "'", req);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    ResponseEntity<Map<String, Object>> missingParam(MissingServletRequestParameterException e, HttpServletRequest req) {
        return body(HttpStatus.BAD_REQUEST, "Missing parameter '" + e.getParameterName() + "'", req);
    }

    // Missing "file" part, or a request that is not multipart at all.
    @ExceptionHandler({MissingServletRequestPartException.class, MultipartException.class})
    ResponseEntity<Map<String, Object>> badUpload(Exception e, HttpServletRequest req) {
        return body(HttpStatus.BAD_REQUEST, "Send the image as multipart/form-data in the 'file' field", req);
    }

    // ================= 401 / 403 / 405 / 413 / 415 / 429 =================

    @ExceptionHandler(BadCredentialsException.class)
    ResponseEntity<Map<String, Object>> badCredentials(BadCredentialsException e, HttpServletRequest req) {
        return body(HttpStatus.UNAUTHORIZED, "Invalid email or password", req);
    }

    @ExceptionHandler(UnauthorizedException.class)
    ResponseEntity<Map<String, Object>> unauthorized(UnauthorizedException e, HttpServletRequest req) {
        return body(HttpStatus.UNAUTHORIZED, e.getMessage(), req);
    }

    @ExceptionHandler(AuthenticationException.class)
    ResponseEntity<Map<String, Object>> authentication(AuthenticationException e, HttpServletRequest req) {
        return body(HttpStatus.UNAUTHORIZED, "Authentication required", req);
    }

    @ExceptionHandler(ForbiddenException.class)
    ResponseEntity<Map<String, Object>> forbidden(ForbiddenException e, HttpServletRequest req) {
        return body(HttpStatus.FORBIDDEN, e.getMessage(), req);
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<Map<String, Object>> accessDenied(AccessDeniedException e, HttpServletRequest req) {
        return body(HttpStatus.FORBIDDEN, "Access denied", req);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<Map<String, Object>> methodNotAllowed(HttpRequestMethodNotSupportedException e, HttpServletRequest req) {
        return body(HttpStatus.METHOD_NOT_ALLOWED, "Method not allowed for this URL", req);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ResponseEntity<Map<String, Object>> tooLarge(MaxUploadSizeExceededException e, HttpServletRequest req) {
        return body(HttpStatus.PAYLOAD_TOO_LARGE, "File is too large (max 5 MB)", req);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    ResponseEntity<Map<String, Object>> mediaType(HttpMediaTypeNotSupportedException e, HttpServletRequest req) {
        return body(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Unsupported content type", req);
    }

    @ExceptionHandler(TooManyRequestsException.class)
    ResponseEntity<Map<String, Object>> tooMany(TooManyRequestsException e, HttpServletRequest req) {
        return body(HttpStatus.TOO_MANY_REQUESTS, e.getMessage(), req);
    }

    // ================= 502 / 503 =================

    @ExceptionHandler(ExternalServiceException.class)
    ResponseEntity<Map<String, Object>> external(ExternalServiceException e, HttpServletRequest req) {
        return body(HttpStatus.BAD_GATEWAY, e.getMessage(), req);
    }

    @ExceptionHandler({RedisConnectionFailureException.class, RedisSystemException.class})
    ResponseEntity<Map<String, Object>> redisDown(Exception e, HttpServletRequest req) {
        log.error("Redis unavailable: {}", e.getClass().getSimpleName());
        return body(HttpStatus.SERVICE_UNAVAILABLE, "Service temporarily unavailable. Please try again shortly", req);
    }

    // ================= everything else =================

    @ExceptionHandler(Exception.class)
    ResponseEntity<Map<String, Object>> general(Exception e, HttpServletRequest req) {
        log.error("Unexpected error on {} {}", req.getMethod(), req.getRequestURI(), e);   // stack trace stays in the log
        return body(HttpStatus.INTERNAL_SERVER_ERROR, "Something went wrong", req);
    }

    private ResponseEntity<Map<String, Object>> body(HttpStatus status, String message, HttpServletRequest req) {
        return ResponseEntity.status(status).body(errorBody(status.value(), message, req.getRequestURI()));
    }
}