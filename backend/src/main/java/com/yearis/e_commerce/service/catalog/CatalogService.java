package com.yearis.e_commerce.service.catalog;

import com.yearis.e_commerce.payload.catalog.CatalogRequest;
import com.yearis.e_commerce.payload.catalog.CatalogResponse;
import com.yearis.e_commerce.payload.catalog.CatalogUpdateRequest;
import com.yearis.e_commerce.payload.catalog.CatalogVariantRequest;
import com.yearis.e_commerce.payload.catalog.CatalogVariantUpdateRequest;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface CatalogService {

    CatalogResponse createCatalog(CatalogRequest request, List<MultipartFile> images);

    CatalogResponse getCatalogById(String catalogId);

    List<CatalogResponse> getAllCatalogs(int pageNo, int pageSize);

    List<CatalogResponse> searchCatalogs(String keyword, int pageNo, int pageSize);

    CatalogResponse updateCatalog(String catalogId, CatalogUpdateRequest request, List<MultipartFile> newImages);

    void deleteCatalog(String catalogId);

    CatalogResponse addVariant(String catalogId, CatalogVariantRequest request, List<MultipartFile> images);

    CatalogResponse updateVariant(String catalogId, String variantId, CatalogVariantUpdateRequest request, List<MultipartFile> newImages);

    CatalogResponse deleteVariant(String catalogId, String variantId);
}
