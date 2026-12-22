package com.evolio.courseservice.repository;

import com.evolio.courseservice.entity.Category;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface CategoryRepository extends MongoRepository<Category, String> {

    boolean existsByNameIgnoreCase(String name);
}
