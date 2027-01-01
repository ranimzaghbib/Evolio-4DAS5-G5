package com.evolio.courseservice.service;

import com.evolio.courseservice.dto.CategoryRequest;
import com.evolio.courseservice.entity.Category;
import com.evolio.courseservice.exception.InvalidFieldException;
import com.evolio.courseservice.repository.CategoryRepository;
import com.evolio.courseservice.repository.CourseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final CourseRepository courseRepository;

    public List<Category> findAll() {
        return categoryRepository.findAll();
    }

    public Category findById(String id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Catégorie introuvable : " + id));
    }

    public Category create(CategoryRequest request) {
        if (categoryRepository.existsByNameIgnoreCase(request.name())) {
            throw new InvalidFieldException(HttpStatus.CONFLICT, "name", "Une catégorie nommée '" + request.name() + "' existe déjà");
        }
        Category category = new Category(null, request.name(), request.description());
        return categoryRepository.save(category);
    }

    public Category update(String id, CategoryRequest request) {
        Category category = findById(id);
        if (!category.getName().equalsIgnoreCase(request.name())
                && categoryRepository.existsByNameIgnoreCase(request.name())) {
            throw new InvalidFieldException(HttpStatus.CONFLICT, "name", "Une catégorie nommée '" + request.name() + "' existe déjà");
        }
        category.setName(request.name());
        category.setDescription(request.description());
        return categoryRepository.save(category);
    }

    public void delete(String id) {
        Category category = findById(id);
        if (courseRepository.existsByCategoryId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Impossible de supprimer la catégorie : des cours l'utilisent encore");
        }
        categoryRepository.delete(category);
    }
}
