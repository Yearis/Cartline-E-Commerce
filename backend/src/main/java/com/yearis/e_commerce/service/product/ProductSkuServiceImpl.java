package com.yearis.e_commerce.service.product;

import com.yearis.e_commerce.document.Catalog;
import com.yearis.e_commerce.entity.OutboxEvent;
import com.yearis.e_commerce.entity.ProductSku;
import com.yearis.e_commerce.entity.Seller;
import com.yearis.e_commerce.entity.User;
import com.yearis.e_commerce.enums.ProductStatus;
import com.yearis.e_commerce.enums.SellerStatus;
import com.yearis.e_commerce.exception.ActionNotAllowedException;
import com.yearis.e_commerce.exception.InventoryException;
import com.yearis.e_commerce.exception.ProductNotFoundException;
import com.yearis.e_commerce.exception.ResourceAccessDeniedException;
import com.yearis.e_commerce.exception.ResourceAlreadyExistsException;
import com.yearis.e_commerce.exception.SellerNotFoundException;
import com.yearis.e_commerce.mapper.ProductSkuMapper;
import com.yearis.e_commerce.payload.sku.ProductSkuRequest;
import com.yearis.e_commerce.payload.sku.ProductSkuResponse;
import com.yearis.e_commerce.payload.sku.ProductSkuUpdateRequest;
import com.yearis.e_commerce.repository.catalog.CatalogRepository;
import com.yearis.e_commerce.repository.outbox.OutboxEventRepository;
import com.yearis.e_commerce.repository.product.ProductSkuRepository;
import com.yearis.e_commerce.security.Utils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductSkuServiceImpl implements ProductSkuService {

    private final ProductSkuRepository productSkuRepository;
    private final CatalogRepository catalogRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final ProductSkuMapper productSkuMapper;
    private final Utils utils;

    @Override
    @Transactional
    public ProductSkuResponse createSku(ProductSkuRequest request) {
        User currentUser = utils.currentUser();
        Seller seller = currentUser.getSeller();

        if (seller == null) {
            throw new SellerNotFoundException("Seller profile not found.");
        }
        
        if (seller.getSellerStatus() != SellerStatus.APPROVED) {
            throw new ActionNotAllowedException("Your seller account is not approved. You cannot list SKUs.");
        }

        Catalog catalog = catalogRepository.findById(request.getCatalogId())
                .orElseThrow(() -> new ProductNotFoundException("Catalog not found with id: " + request.getCatalogId()));

        boolean variantExists = catalog.getVariants().stream()
                .anyMatch(v -> v.getVariantId().equals(request.getVariantId()));

        if (!variantExists) {
            throw new ProductNotFoundException("Variant not found with id: " + request.getVariantId());
        }

        if (productSkuRepository.existsBySellerIdAndVariantId(seller.getId(), request.getVariantId())) {
            throw new ResourceAlreadyExistsException("You already have a SKU listing for this variant.");
        }

        if (productSkuRepository.existsBySkuCode(request.getSkuCode())) {
            throw new ResourceAlreadyExistsException("SKU code already exists: " + request.getSkuCode());
        }

        ProductSku sku = productSkuMapper.toEntity(request);
        sku.setSeller(seller);
        if (sku.getInventory() == 0) {
            sku.setStatus(ProductStatus.OUT_OF_STOCK);
        }

        ProductSku saved = productSkuRepository.save(sku);
        writeOutboxEvent(saved.getId(), "SKU_CREATED");
        return productSkuMapper.toResponse(saved);
    }

    @Override
    public ProductSkuResponse getSkuById(Long skuId) {
        ProductSku sku = findSkuOrThrow(skuId);
        return productSkuMapper.toResponse(sku);
    }

    @Override
    public List<ProductSkuResponse> getSkusByCatalog(String catalogId) {
        return productSkuRepository.findByCatalogIdAndStatus(catalogId, ProductStatus.ACTIVE).stream()
                .map(productSkuMapper::toResponse)
                .toList();
    }

    @Override
    public List<ProductSkuResponse> getSkusByVariant(String catalogId, String variantId) {
        return productSkuRepository
                .findByCatalogIdAndVariantIdAndStatusOrderByPriceAsc(catalogId, variantId, ProductStatus.ACTIVE)
                .stream()
                .map(productSkuMapper::toResponse)
                .sorted(Comparator.comparing(ProductSkuResponse::getDiscountedPrice))
                .toList();
    }

    @Override
    public List<ProductSkuResponse> getMySkus() {
        Seller seller = requireCurrentSeller();
        return productSkuRepository.findBySellerId(seller.getId()).stream()
                .map(productSkuMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public ProductSkuResponse updateSku(Long skuId, ProductSkuUpdateRequest request) {
        ProductSku sku = findSkuOrThrow(skuId);

        verifyOwnerOrAdmin(sku);

        productSkuMapper.updateEntityFromRequest(request, sku);
        
        if (request.getInventory() != null && request.getStatus() == null) {
            sku.setStatus(request.getInventory() > 0 ? ProductStatus.ACTIVE : ProductStatus.OUT_OF_STOCK);
        }

        ProductSku saved = productSkuRepository.save(sku);

        writeOutboxEvent(saved.getId(), "SKU_UPDATED");

        return productSkuMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public void deleteSku(Long skuId) {
        ProductSku sku = findSkuOrThrow(skuId);

        verifyOwnerOrAdmin(sku);

        sku.setStatus(ProductStatus.ARCHIVED);

        sku.setInventory(0);

        productSkuRepository.save(sku);

        writeOutboxEvent(sku.getId(), "SKU_DELETED");
    }

    @Override
    public long countActiveSkusByCatalog(String catalogId) {
        return productSkuRepository.countByCatalogIdAndStatus(catalogId, ProductStatus.ACTIVE);
    }

    @Override
    public long countMySkus() {
        Seller seller = requireCurrentSeller();
        return productSkuRepository.countBySellerId(seller.getId());
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void reduceStock(Long skuId, int quantity) {
        ProductSku sku = findSkuOrThrow(skuId);
        
        int newStock = sku.getInventory() - quantity;        
        
        if (newStock < 0) {
            throw new InventoryException("Insufficient inventory for SKU: " + sku.getSkuCode());
        }
        
        sku.setInventory(newStock);
        sku.setSalesCount(sku.getSalesCount() + quantity);
        
        if (newStock == 0) {
            sku.setStatus(ProductStatus.OUT_OF_STOCK);
        }
        
        productSkuRepository.save(sku);
        
        if (newStock == 0) writeOutboxEvent(sku.getId(), "SKU_UPDATED");
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void increaseStock(Long skuId, int quantity) {
        ProductSku sku = findSkuOrThrow(skuId);

        boolean wasZero = sku.getInventory() == 0;
        
        int newStock = sku.getInventory() + quantity;
        
        sku.setInventory(newStock);
        sku.setSalesCount(Math.max(0L, sku.getSalesCount() - quantity));
        
        if (sku.getStatus() == ProductStatus.OUT_OF_STOCK && newStock > 0) {
            sku.setStatus(ProductStatus.ACTIVE);
        }
        
        productSkuRepository.save(sku);

        // only update search index if its stock got increased from 0 that way its back in search
        if (wasZero) writeOutboxEvent(sku.getId(), "SKU_UPDATED");
    }

    @Override
    @Transactional
    public void archiveAllBySeller(Long sellerId) {
        List<ProductSku> skus = productSkuRepository.findBySellerId(sellerId);

        if (skus.isEmpty()) {
            return;
        }

        skus.forEach(sku -> {
            sku.setStatus(ProductStatus.ARCHIVED);
            sku.setInventory(0);
        });

        productSkuRepository.saveAll(skus);
        
        skus.forEach(sku -> writeOutboxEvent(sku.getId(), "SKU_DELETED"));
    }

    private ProductSku findSkuOrThrow(Long skuId) {
        return productSkuRepository.findById(skuId)
                .orElseThrow(() -> new ProductNotFoundException("SKU not found with id: " + skuId));
    }

    private Seller requireCurrentSeller() {
        User user = utils.currentUser();

        if (user.getSeller() == null) {
            throw new SellerNotFoundException("Seller profile not found.");
        }
        
        return user.getSeller();
    }

    private void verifyOwnerOrAdmin(ProductSku sku) {
        User currentUser = utils.currentUser();
        
        boolean isAdmin = currentUser.getRoles().stream()
                .anyMatch(r -> "ROLE_ADMIN".equals(r.getName()));
        
        boolean isOwner = sku.getSeller().getId().equals(currentUser.getId());

        if (!isAdmin && !isOwner) {
            throw new ResourceAccessDeniedException("You do not have permission to modify this SKU.");
        }
    }

    private void writeOutboxEvent(Long skuId, String eventType) {
        OutboxEvent event = new OutboxEvent();
        event.setAggregateType("SKU");
        event.setAggregateId(String.valueOf(skuId));
        event.setEventType(eventType);
        outboxEventRepository.save(event);
    }
}
