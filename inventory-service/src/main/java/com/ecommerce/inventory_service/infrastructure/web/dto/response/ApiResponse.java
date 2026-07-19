package com.ecommerce.inventory_service.infrastructure.web.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {
  @Builder.Default private int code = 200;
  private String message;
  private T data;
  private Map<String, String> errors;

  public static <T> ApiResponse<T> success(T data) {
    return ApiResponse.<T>builder().code(200).message("Success").data(data).build();
  }

  public static <T> ApiResponse<T> success(T data, String message) {
    return ApiResponse.<T>builder().code(200).message(message).data(data).build();
  }
}
