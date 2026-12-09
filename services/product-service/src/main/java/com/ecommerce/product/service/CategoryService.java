package com.ecommerce.product.service;

import com.ecommerce.common.web.ApiException;
import com.ecommerce.product.domain.Category;
import com.ecommerce.product.repository.CategoryRepository;
import com.ecommerce.product.web.CategoryResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categories;

    @Transactional(readOnly = true)
    public List<CategoryResponse> list() {
        return categories.findAll().stream().map(CategoryResponse::from).toList();
    }

    @Transactional
    public CategoryResponse create(String name) {
        if (categories.existsByNameIgnoreCase(name)) {
            throw ApiException.conflict("Category already exists: " + name);
        }
        return CategoryResponse.from(categories.save(Category.create(name.trim())));
    }
}
