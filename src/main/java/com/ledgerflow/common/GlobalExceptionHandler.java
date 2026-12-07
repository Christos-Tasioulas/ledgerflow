package com.ledgerflow.common;

import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final MediaType PROBLEM_JSON = MediaType.APPLICATION_PROBLEM_JSON;

    private ResponseEntity<ProblemDetail> buildProblem(
            HttpStatus status,
            String title,
            String detail,
            String problemSlug,
            HttpServletRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        problem.setType(URI.create("about:blank"));
        problem.setInstance(URI.create(request.getRequestURI()));
        return ResponseEntity.status(status).contentType(PROBLEM_JSON).body(problem);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpServletRequest request) {
        ResponseEntity<ProblemDetail> response = buildProblem(
                HttpStatus.BAD_REQUEST,
                "Validation Failed",
                "One or more request fields failed validation.",
                "validation-error",
                request);

        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            errors.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        assert response.getBody() != null;
        response.getBody().setProperty("errors", errors);
        return response;
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ProblemDetail> handleConstraintViolation(
            ConstraintViolationException ex, HttpServletRequest request) {
        ResponseEntity<ProblemDetail> response = buildProblem(
                HttpStatus.BAD_REQUEST,
                "Constraint Violation",
                "One or more query or path parameters failed validation.",
                "constraint-violation",
                request);

        Map<String, String> violations = new LinkedHashMap<>();
        ex.getConstraintViolations().forEach(violation -> {
            String property = violation.getPropertyPath() != null
                    ? violation.getPropertyPath().toString()
                    : "parameter";
            violations.putIfAbsent(property, violation.getMessage());
        });
        assert response.getBody() != null;
        response.getBody().setProperty("violations", violations);
        return response;
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ProblemDetail> handleTypeMismatch(
            MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        String paramName = ex.getName();
        String rejectedValue = Objects.toString(ex.getValue(), "null");
        String expectedType = ex.getRequiredType() != null
                ? ex.getRequiredType().getSimpleName()
                : "valid value";

        ResponseEntity<ProblemDetail> response = buildProblem(
                HttpStatus.BAD_REQUEST,
                "Invalid Parameter Type",
                "Parameter '" + paramName + "' with value '" + rejectedValue
                        + "' could not be converted to " + expectedType + ".",
                "invalid-parameter",
                request);
        assert response.getBody() != null;
        response.getBody().setProperty("parameter", paramName);
        response.getBody().setProperty("rejectedValue", rejectedValue);
        return response;
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ProblemDetail> handleMissingParam(
            MissingServletRequestParameterException ex, HttpServletRequest request) {
        ResponseEntity<ProblemDetail> response = buildProblem(
                HttpStatus.BAD_REQUEST,
                "Missing Required Parameter",
                "Required query parameter '" + ex.getParameterName() + "' is missing.",
                "missing-parameter",
                request);
        assert response.getBody() != null;
        response.getBody().setProperty("parameter", ex.getParameterName());
        return response;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ProblemDetail> handleUnreadableBody(
            HttpMessageNotReadableException ex, HttpServletRequest request) {
        return buildProblem(
                HttpStatus.BAD_REQUEST,
                "Malformed Request Body",
                "Request body is unreadable or contains invalid syntax/values.",
                "malformed-body",
                request);
    }

    @ExceptionHandler({EntityNotFoundException.class, NoSuchElementException.class})
    public ResponseEntity<ProblemDetail> handleNotFound(
            RuntimeException ex, HttpServletRequest request) {
        String detail = (ex.getMessage() != null && !ex.getMessage().isBlank())
                ? ex.getMessage()
                : "Requested resource was not found.";
        return buildProblem(
                HttpStatus.NOT_FOUND,
                "Resource Not Found",
                detail,
                "not-found",
                request);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ProblemDetail> handleIllegalArgument(
            IllegalArgumentException ex, HttpServletRequest request) {
        String detail = (ex.getMessage() != null && !ex.getMessage().isBlank())
                ? ex.getMessage()
                : "Invalid argument provided.";
        return buildProblem(
                HttpStatus.BAD_REQUEST,
                "Bad Request",
                detail,
                "bad-request",
                request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> handleDataIntegrityViolation(
            DataIntegrityViolationException ex, HttpServletRequest request) {
        return buildProblem(
                HttpStatus.CONFLICT,
                "Data Integrity Conflict",
                "Operation conflicts with existing data or a database constraint (such as uniqueness or foreign key rules).",
                "conflict",
                request);
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ProblemDetail> handleIllegalState(
            IllegalStateException ex, HttpServletRequest request) {
        String detail = (ex.getMessage() != null && !ex.getMessage().isBlank())
                ? ex.getMessage()
                : "Operation cannot be completed in the current state.";
        return buildProblem(
                HttpStatus.CONFLICT,
                "Invalid State Transition",
                detail,
                "conflict",
                request
        );
    }
}