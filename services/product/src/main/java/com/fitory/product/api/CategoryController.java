package com.fitory.product.api;

import com.fitory.product.domain.Category;
import com.fitory.product.domain.CodeTable;
import java.util.Arrays;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CategoryController {

    public record SubTypeResponse(String code, String name) {}

    public record CategoryResponse(String code, String name, List<SubTypeResponse> subTypes) {}

    private final CodeTable codes;

    public CategoryController(CodeTable codes) {
        this.codes = codes;
    }

    @GetMapping("/api/categories")
    List<CategoryResponse> categories() {
        return Arrays.stream(Category.values())
                .map(c -> new CategoryResponse(c.name(), c.displayName(),
                        codes.subTypesOf(c).stream().map(s -> new SubTypeResponse(s.code(), s.name())).toList()))
                .toList();
    }
}
