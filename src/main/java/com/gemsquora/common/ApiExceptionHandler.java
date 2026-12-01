package com.gemsquora.common;
import com.gemsquora.product.ProductNotFoundException;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import java.time.Instant;
import java.util.Map;
@RestControllerAdvice
public class ApiExceptionHandler {
 @ExceptionHandler(ProductNotFoundException.class) @ResponseStatus(HttpStatus.NOT_FOUND) public Map<String,Object> notFound(RuntimeException e){return Map.of("timestamp",Instant.now(),"status",404,"error","Not Found","message",e.getMessage());}
 @ExceptionHandler(org.springframework.web.server.ResponseStatusException.class) public ResponseEntity<Map<String,Object>> status(org.springframework.web.server.ResponseStatusException e){HttpStatusCode status=e.getStatusCode();return ResponseEntity.status(status).body(Map.of("timestamp",Instant.now(),"status",status.value(),"error",status.toString(),"message",e.getReason()==null?"Request failed":e.getReason()));}
 @ExceptionHandler(Exception.class) public ResponseEntity<Map<String,Object>> generic(Exception e){return ResponseEntity.badRequest().body(Map.of("timestamp",Instant.now(),"status",400,"error","Bad Request","message",e.getMessage()==null?"Request failed":e.getMessage()));}
}
