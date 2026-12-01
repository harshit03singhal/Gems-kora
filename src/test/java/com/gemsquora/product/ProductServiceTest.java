package com.gemsquora.product;

import com.gemsquora.category.CategoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import java.math.BigDecimal;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ProductServiceTest {
    private ProductRepository products;
    private ProductService service;

    @BeforeEach
    void setUp() {
        products = mock(ProductRepository.class);
        service = new ProductService(products, mock(CategoryRepository.class));
    }

    @Test
    void rejectsPriceRangeWhenMinimumIsAboveMaximum() {
        assertThrows(IllegalArgumentException.class, () -> service.findAll(null, null, null,
                new BigDecimal("20"), new BigDecimal("10"), null, null, null, null,
                0, 12, "price", "asc"));
        verifyNoInteractions(products);
    }

    @Test
    void rejectsUnknownSortFields() {
        assertThrows(IllegalArgumentException.class, () -> service.findAll(null, null, null,
                null, null, null, null, null, null, 0, 12, "sku;drop table products", "asc"));
        verifyNoInteractions(products);
    }

    @Test
    void clampsPageSizeAndReturnsPageFromRepository() {
        when(products.findAll(any(org.springframework.data.jpa.domain.Specification.class), any(org.springframework.data.domain.Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 100), 0));

        var result = service.findAll("sapphire", "sapphire", ProductType.GEMSTONE,
                new BigDecimal("100"), new BigDecimal("50000"), "Oval", "Blue", "Blue Sapphire",
                true, -3, 500, "featured", "desc");

        assertEquals(0, result.getNumber());
        assertEquals(100, result.getSize());
        verify(products).findAll(any(org.springframework.data.jpa.domain.Specification.class),
                argThat((org.springframework.data.domain.Pageable pageable) -> pageable.getPageNumber() == 0 && pageable.getPageSize() == 100
                        && pageable.getSort().getOrderFor("featured").isDescending()));
    }
}
