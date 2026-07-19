package com.ecommerce.product_service.application.command.dtos;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CategoryRequest {
  @NotBlank(message = "Name is required")
  @Schema(description = "The name of the category", example = "Electronics")
  private String name;

  @Schema(
      description = "A brief description of the category",
      example = "Electronic devices and accessories")
  private String description;
}
