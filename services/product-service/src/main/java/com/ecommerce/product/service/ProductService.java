package com.ecommerce.product.service;

import com.ecommerce.common.web.ApiException;
import com.ecommerce.common.web.PageResponse;
import com.ecommerce.product.domain.Category;
import com.ecommerce.product.domain.Product;
import com.ecommerce.product.repository.CategoryRepository;
import com.ecommerce.product.repository.ProductRepository;
import com.ecommerce.product.repository.ProductSpecifications;
import com.ecommerce.product.web.ProductRequest;
import com.ecommerce.product.web.ProductResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProductService {

    private static final Set<String> SORTABLE_FIELDS = Set.of("name", "price", "createdAt");
    private static final int MAX_PAGE_SIZE = 100;

    private final ProductRepository products;
    private final CategoryRepository categories;

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> search(String q, UUID categoryId, BigDecimal minPrice, BigDecimal maxPrice,
                                                int page, int size, String sortBy, String direction) {
        if (!SORTABLE_FIELDS.contains(sortBy)) {
            throw ApiException.badRequest("Unsupported sort field '" + sortBy + "', allowed: " + SORTABLE_FIELDS);
        }
        Sort.Direction sortDirection = parseDirection(direction);
        Sort sort = Sort.by(sortDirection, sortBy);
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE), sort);

        return PageResponse.of(products
                .findAll(ProductSpecifications.search(q, categoryId, minPrice, maxPrice), pageable)
                .map(ProductResponse::from));
    }

    /** Hot read path (cart/order services call it on every add-to-cart and checkout) -> cached in Redis. */
    @Cacheable(value = "products", key = "#id.toString()")
    @Transactional(readOnly = true)
    public ProductResponse getById(UUID id) {
        return products.findById(id).map(ProductResponse::from)
                .orElseThrow(() -> ApiException.notFound("Product not found: " + id));
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        if (products.existsBySku(request.sku())) {
            throw ApiException.conflict("SKU already exists: " + request.sku());
        }
        Product product = Product.create(request.name(), request.description(), request.price(),
                request.sku(), findCategory(request.categoryId()));
        return ProductResponse.from(products.save(product));
    }

    @CacheEvict(value = "products", key = "#id.toString()")
    @Transactional
    public ProductResponse update(UUID id, ProductRequest request) {
        Product product = products.findById(id)
                .orElseThrow(() -> ApiException.notFound("Product not found: " + id));
        product.update(request.name(), request.description(), request.price(), findCategory(request.categoryId()));
        return ProductResponse.from(product);
    }

    @CacheEvict(value = "products", key = "#id.toString()")
    @Transactional
    public void delete(UUID id) {
        Product product = products.findById(id)
                .orElseThrow(() -> ApiException.notFound("Product not found: " + id));
        product.deactivate();
    }

    private Category findCategory(UUID categoryId) {
        return categories.findById(categoryId)
                .orElseThrow(() -> ApiException.badRequest("Unknown category: " + categoryId));
    }

    private static Sort.Direction parseDirection(String direction) {
        if ("asc".equalsIgnoreCase(direction)) {
            return Sort.Direction.ASC;
        }
        if ("desc".equalsIgnoreCase(direction)) {
            return Sort.Direction.DESC;
        }
        throw ApiException.badRequest("Unsupported sort direction '" + direction + "', allowed: asc, desc");
    }
}
