package com.gemsquora.category;

import jakarta.persistence.*;

@Entity
@Table(name = "categories")
public class Category {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, unique = true, length = 120) private String slug;
    @Column(nullable = false, length = 160) private String name;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "parent_id") private Category parent;
    @Column(nullable = false) private int sortOrder;
    @Column(nullable = false) private boolean active = true;

    public Category() {}
    public Long getId() { return id; }
    public String getSlug() { return slug; }
    public String getName() { return name; }
    public Category getParent() { return parent; }
    public int getSortOrder() { return sortOrder; }
    public boolean isActive() { return active; }
    public void setName(String name) { this.name = name; }
    public void setSlug(String slug) { this.slug = slug; }
    public void setParent(Category parent) { this.parent = parent; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
    public void setActive(boolean active) { this.active = active; }
}
