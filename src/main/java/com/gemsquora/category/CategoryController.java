package com.gemsquora.category;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {
    private final CategoryRepository repository;
    public CategoryController(CategoryRepository repository) { this.repository = repository; }
    @GetMapping public List<CategoryResponse> list() {
        return repository.findAllByActiveTrueOrderBySortOrderAscNameAsc().stream().map(CategoryResponse::from).toList();
    }
}
