package com.gemsquora.category;

public record CategoryResponse(Long id, String slug, String name, Long parentId, String parentSlug, int sortOrder, boolean active) {
    public static CategoryResponse from(Category category) {
        Category parent = category.getParent();
        return new CategoryResponse(category.getId(), category.getSlug(), category.getName(),
                parent == null ? null : parent.getId(), parent == null ? null : parent.getSlug(), category.getSortOrder(), category.isActive());
    }
}
