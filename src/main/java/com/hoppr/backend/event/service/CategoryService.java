package com.hoppr.backend.event.service;

import java.util.List;

import com.hoppr.backend.event.dto.CategoryRequest;
import com.hoppr.backend.event.dto.CategoryResponse;
import com.hoppr.backend.event.entity.EventCategory;
import com.hoppr.backend.event.repository.EventCategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final EventCategoryRepository categoryRepository;

    @Transactional(readOnly = true)
    public List<CategoryResponse> listCategories() {
        return categoryRepository.findAll(Sort.by(Sort.Direction.ASC, "name"))
                .stream()
                .map(CategoryResponse::from)
                .toList();
    }

    @Transactional
    public CategoryResponse createCategory(CategoryRequest request) {
        String trimmedName = request.name().trim();
        if (categoryRepository.existsByNameIgnoreCase(trimmedName)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Category already exists");
        }

        EventCategory category = new EventCategory();
        category.setName(trimmedName);
        return CategoryResponse.from(categoryRepository.save(category));
    }
}
