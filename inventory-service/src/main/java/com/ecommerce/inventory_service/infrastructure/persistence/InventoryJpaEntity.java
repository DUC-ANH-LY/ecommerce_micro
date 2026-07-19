package com.ecommerce.inventory_service.infrastructure.persistence;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
    name = "inventory",
    indexes = {@Index(name = "idx_product_id", columnList = "product_id", unique = true)})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InventoryJpaEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "product_id", nullable = false, unique = true)
  private String productId;

  @Column(name = "quantity", nullable = false)
  private Integer quantity;
}
