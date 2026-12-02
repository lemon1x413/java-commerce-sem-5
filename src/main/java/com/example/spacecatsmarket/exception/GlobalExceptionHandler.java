package com.example.spacecatsmarket.exception;

import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        String detail = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> "Field '" + fe.getField() + "': " + fe.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return validationProblem(detail, request);
    }

    @ExceptionHandler({ProductNotFoundException.class, OrderNotFoundException.class,
            CategoryNotFoundException.class})
    public ProblemDetail handleProductNotFound(
            RuntimeException ex, HttpServletRequest request) {
        ProblemDetail problemDetail = ProblemDetail.forStatus(HttpStatus.NOT_FOUND);
        problemDetail.setType(URI.create("https://cosmo-cats.market/errors/not-found"));
        problemDetail.setTitle("Resource not found");
        problemDetail.setDetail(ex.getMessage());
        problemDetail.setInstance(URI.create(request.getRequestURI()));
        return problemDetail;
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleIntegrityViolation(
            DataIntegrityViolationException ex, HttpServletRequest request) {
        String cause = String.valueOf(ex.getMostSpecificCause().getMessage());
        if (cause.contains("uq_product_category_lower_name")) {
            return conflict("A product with this name already exists in this category.", request);
        }
        if (cause.contains("fk_order_item_product")) {
            return conflict("Product is part of existing orders and cannot be deleted.", request);
        }
        if (cause.contains("uq_category_name")) {
            return conflict("A category with this name already exists.", request);
        }
        if (cause.contains("fk_product_category")) {
            return conflict("Category still has products and cannot be deleted.", request);
        }
        ProblemDetail problemDetail = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
        problemDetail.setType(URI.create("https://cosmo-cats.market/errors/validation"));
        problemDetail.setTitle("Data rejected");
        problemDetail.setDetail("The data violates a database constraint.");
        problemDetail.setInstance(URI.create(request.getRequestURI()));
        return problemDetail;
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ProblemDetail handleConcurrentUpdate(HttpServletRequest request) {
        return conflict("The resource was changed by someone else. Reload it and retry.", request);
    }

    private ProblemDetail conflict(String detail, HttpServletRequest request) {
        ProblemDetail problemDetail = ProblemDetail.forStatus(HttpStatus.CONFLICT);
        problemDetail.setType(URI.create("https://cosmo-cats.market/errors/conflict"));
        problemDetail.setTitle("Data conflict");
        problemDetail.setDetail(detail);
        problemDetail.setInstance(URI.create(request.getRequestURI()));
        return problemDetail;
    }

    @ExceptionHandler(UnknownReferenceException.class)
    public ProblemDetail handleUnknownReference(
            UnknownReferenceException ex, HttpServletRequest request) {
        ProblemDetail problemDetail = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
        problemDetail.setType(URI.create("https://cosmo-cats.market/errors/unknown-" + ex.getKind()));
        problemDetail.setTitle("Unknown " + ex.getKind());
        problemDetail.setDetail(ex.getMessage());
        problemDetail.setInstance(URI.create(request.getRequestURI()));
        return problemDetail;
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException ex, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        String detail = ex.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream()
                        .map(error -> "Parameter '" + result.getMethodParameter().getParameterName()
                                + "': " + error.getDefaultMessage()))
                .collect(Collectors.joining("; "));
        return validationProblem(detail, request);
    }

    private ResponseEntity<Object> validationProblem(String detail, WebRequest request) {
        ProblemDetail problemDetail = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
        problemDetail.setType(URI.create("https://cosmo-cats.market/errors/validation"));
        problemDetail.setTitle("Validation failed");
        problemDetail.setDetail(detail);
        if (request instanceof ServletWebRequest servletWebRequest) {
            problemDetail.setInstance(URI.create(
                    servletWebRequest.getRequest().getRequestURI()));
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(problemDetail);
    }
}
