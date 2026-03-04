package com.example.chat.controller;

import com.example.chat.error.ApiError;
import com.example.chat.utility.ErrorUtil;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ApiError handleConstraintException(MethodArgumentNotValidException ex) {
        /*Map<String, String> errorMap = new HashMap<>();
        errorMap.put("error","Validation failed");
        String validationErrors = ex.getBindingResult().getAllErrors().stream()
                .map(ObjectError::getDefaultMessage)
                .collect(Collectors.joining(", "));
        errorMap.put("details", ex.getBindingResult().getAllErrors().get(0).getDefaultMessage());*/
        String validationErrors = ex.getBindingResult().getAllErrors().stream()
                .map(ObjectError::getDefaultMessage)
                .collect(Collectors.joining(", "));
        ApiError errorMessage = ErrorUtil.generateApiError("PATH", HttpStatus.BAD_REQUEST.getReasonPhrase(), validationErrors);
        return errorMessage;
    }

    @ResponseStatus(HttpStatus.OK)
    @ExceptionHandler({AuthorizationDeniedException.class})
    public ApiError handleAuthorizationDeniedException(AuthorizationDeniedException ex) {
        /*Map<String, String> errorMap = new HashMap<>();
        errorMap.put("error", "unauthorized");
        errorMap.put("message", "Missing or invalid token");*/
        ApiError errorMessage = ErrorUtil.generateApiError("PATH", HttpStatus.FORBIDDEN.getReasonPhrase(), ex.getMessage());
        return errorMessage;
    }

    @ResponseStatus(HttpStatus.OK)
    @ExceptionHandler({InsufficientAuthenticationException.class})
    public ApiError handleInsufficientAuthenticationException(InsufficientAuthenticationException ex) {
        /*Map<String, String> errorMap = new HashMap<>();
        errorMap.put("error", "unauthorized");
        errorMap.put("message", "Missing or invalid token");*/
        ApiError errorMessage = ErrorUtil.generateApiError("PATH", HttpStatus.UNAUTHORIZED.getReasonPhrase(), ex.getMessage());
        return errorMessage;
    }

}
