package com.gemsquora.product;
public class ProductNotFoundException extends RuntimeException {
 public ProductNotFoundException(Long id){super("Product not found: "+id);}
 public ProductNotFoundException(String slug){super("Product not found: "+slug);}
}
