package com.gemsquora.product;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.domain.Page;
import java.math.BigDecimal;
@RestController @RequestMapping("/api/products")
public class ProductController {
 private final ProductService service; public ProductController(ProductService service){this.service=service;}
 @GetMapping public Page<ProductResponse> list(@RequestParam(required=false) String q,
   @RequestParam(required=false) String category,@RequestParam(required=false) ProductType type,
   @RequestParam(required=false) BigDecimal minPrice,@RequestParam(required=false) BigDecimal maxPrice,
   @RequestParam(required=false) String shape,@RequestParam(required=false) String color,
   @RequestParam(required=false) String variety,@RequestParam(required=false) Boolean featured,
   @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="12") int size,
   @RequestParam(defaultValue="createdAt") String sort,@RequestParam(defaultValue="desc") String direction) {
  return service.findAll(q,category,type,minPrice,maxPrice,shape,color,variety,featured,page,size,sort,direction);
 }
 @GetMapping("/slug/{slug}") public ProductResponse getBySlug(@PathVariable String slug){return service.findBySlug(slug);}
 @GetMapping("/{id}") public ProductResponse get(@PathVariable Long id){return service.findById(id);}
 @PostMapping @ResponseStatus(HttpStatus.CREATED) public ProductResponse create(@Valid @RequestBody ProductRequest r){return service.create(r);}
 @PutMapping("/{id}") public ProductResponse update(@PathVariable Long id,@Valid @RequestBody ProductRequest r){return service.update(id,r);}
 @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable Long id){service.delete(id);}
}
