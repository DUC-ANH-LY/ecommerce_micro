package com.ecommerce.order_service.infrastructure.web.exception;

import com.ecommerce.order_service.infrastructure.exception.AppException;
import com.ecommerce.order_service.infrastructure.exception.ErrorCode;
import com.ecommerce.order_service.infrastructure.web.dto.response.ApiResponse;
import java.util.HashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

  @ExceptionHandler(value = Exception.class)
  public ResponseEntity<ApiResponse<Object>> handlingRuntimeException(Exception exception) {
    log.error("Exception: ", exception);
    ApiResponse<Object> apiResponse = new ApiResponse<>();
    apiResponse.setCode(ErrorCode.UNCATEGORIZED_EXCEPTION.getCode());
    apiResponse.setMessage(ErrorCode.UNCATEGORIZED_EXCEPTION.getMessage());
    return ResponseEntity.status(ErrorCode.UNCATEGORIZED_EXCEPTION.getStatusCode())
        .body(apiResponse);
  }

  @ExceptionHandler(value = AppException.class)
  public ResponseEntity<ApiResponse<Object>> handlingAppException(AppException exception) {
    log.error("AppException: ", exception);
    ErrorCode errorCode = exception.getErrorCode();
    ApiResponse<Object> apiResponse = new ApiResponse<>();
    apiResponse.setCode(errorCode.getCode());
    apiResponse.setMessage(errorCode.getMessage());
    return ResponseEntity.status(errorCode.getStatusCode()).body(apiResponse);
  }

  @ExceptionHandler(value = MethodArgumentNotValidException.class)
  public ResponseEntity<ApiResponse<Object>> handlingValidation(
      MethodArgumentNotValidException exception) {
    log.error("Validation Exception: ", exception);

    Map<String, String> errors = new HashMap<>();
    exception
        .getBindingResult()
        .getFieldErrors()
        .forEach(
            error -> {
              errors.put(error.getField(), error.getDefaultMessage());
            });
    exception
        .getBindingResult()
        .getGlobalErrors()
        .forEach(
            error -> {
              errors.put(error.getObjectName(), error.getDefaultMessage());
            });

    ErrorCode errorCode = ErrorCode.VALIDATION_ERROR;
    ApiResponse<Object> apiResponse =
        ApiResponse.builder()
            .code(errorCode.getCode())
            .message("Validation failed")
            .errors(errors)
            .build();

    return ResponseEntity.status(errorCode.getStatusCode()).body(apiResponse);
  }
}
