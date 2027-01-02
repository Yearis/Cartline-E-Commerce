package com.yearis.e_commerce.repository.catalog;

import com.yearis.e_commerce.document.Catalog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CatalogRepository extends MongoRepository<Catalog, String> {

    List<Catalog> findByNameContainingIgnoreCase(String name);

    List<Catalog> findByBrandIgnoreCase(String brand);

    List<Catalog> findByCategoriesIgnoreCase(String category);

    Page<Catalog> findByNameContainingIgnoreCaseOrBrandContainingIgnoreCase(String name, String brand, Pageable pageable);
}
