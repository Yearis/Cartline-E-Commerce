package com.yearis.e_commerce.entity;

import com.yearis.e_commerce.enums.ProductStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Entity
@Table(
    name = "product_skus",
    uniqueConstraints = @UniqueConstraint(name = "uk_seller_variant", columnNames = {"seller_id", "variant_id"})
)
public class ProductSku {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "catalog_id", nullable = false)
    private String catalogId;

    @Column(name = "variant_id", nullable = false)
    private String variantId;

    @Column(name = "sku_code", nullable = false, unique = true)
    private String skuCode;

    @Column(name = "price", nullable = false)
    private BigDecimal price;

    @Column(name = "discount")
    private BigDecimal discount;

    @Min(0)
    @Column(name = "inventory", nullable = false)
    private int inventory;

    @Min(1)
    @Column(name = "shipping_days", nullable = false)
    private int shippingDays = 3;

    @Column(name = "sales_count", nullable = false)
    private long salesCount = 0L;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private ProductStatus status = ProductStatus.ACTIVE;

    @Version
    private Long version;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "seller_id", nullable = false)
    private Seller seller;
}
