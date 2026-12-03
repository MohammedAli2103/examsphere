package com.examsphere.common.exception;

import com.examsphere.common.dto.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.stream.Collectors;

/**
 * Centralized exception handler translating domain, security, and validation failures
 * into JSON {@link ApiResponse} payloads for API calls or Thymeleaf error views for web requests.
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BaseDomainException.class)
    public Object handleDomainException(BaseDomainException ex,
                                        HttpServletRequest request,
                                        HttpServletResponse response) {
        log.warn("Domain exception [{}] on {}: {}", ex.getErrorCode(), request.getRequestURI(), ex.getMessage());
        if (isApiRequest(request)) {
            return ResponseEntity.status(ex.getStatus())
                    .body(ApiResponse.error(ex.getErrorCode(), ex.getMessage()));
        }
        return buildErrorView(ex.getStatus(), ex.getErrorCode(), ex.getMessage(), response);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public Object handleAccessDenied(AccessDeniedException ex,
                                     HttpServletRequest request,
                                     HttpServletResponse response) {
        log.warn("Access denied on {}: {}", request.getRequestURI(), ex.getMessage());
        if (isApiRequest(request)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(ApiResponse.error("ACCESS_DENIED", "You do not have permission to perform this action."));
        }
        return buildErrorView(HttpStatus.FORBIDDEN, "ACCESS_DENIED",
                "You do not have permission to access this resource.", response);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Object handleValidationException(MethodArgumentNotValidException ex,
                                            HttpServletRequest request,
                                            HttpServletResponse response) {
        String details = ex.getBindingResult().getFieldErrors().stream()
                .map(err -> err.getField() + ": " + err.getDefaultMessage())
                .collect(Collectors.joining("; "));
        if (isApiRequest(request)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(ApiResponse.error("VALIDATION_FAILED", details));
        }
        return buildErrorView(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", details, response);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public Object handleNotFound(NoResourceFoundException ex,
                                 HttpServletRequest request,
                                 HttpServletResponse response) {
        if (isApiRequest(request)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiResponse.error("NOT_FOUND", "The requested endpoint was not found."));
        }
        return buildErrorView(HttpStatus.NOT_FOUND, "NOT_FOUND",
                "The page you requested could not be found.", response);
    }

    @ExceptionHandler(Exception.class)
    public Object handleUnexpected(Exception ex,
                                   HttpServletRequest request,
                                   HttpServletResponse response) {
        log.error("Unhandled exception on {}", request.getRequestURI(), ex);
        if (isApiRequest(request)) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("INTERNAL_ERROR", "An unexpected server error occurred."));
        }
        return buildErrorView(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
                "An unexpected error occurred. Please contact support if the issue persists.", response);
    }

    private boolean isApiRequest(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String accept = request.getHeader("Accept");
        return uri.startsWith("/api/")
                || "XMLHttpRequest".equalsIgnoreCase(request.getHeader("X-Requested-With"))
                || (accept != null && accept.contains("application/json") && !accept.contains("text/html"));
    }

    private ModelAndView buildErrorView(HttpStatus status,
                                        String errorCode,
                                        String message,
                                        HttpServletResponse response) {
        response.setStatus(status.value());
        String viewName = switch (status.value()) {
            case 403 -> "error/403";
            case 404 -> "error/404";
            default -> "error/error";
        };
        ModelAndView mav = new ModelAndView(viewName);
        mav.addObject("statusCode", status.value());
        mav.addObject("errorTitle", status.getReasonPhrase());
        mav.addObject("errorCode", errorCode);
        mav.addObject("errorMessage", message);
        return mav;
    }
}
