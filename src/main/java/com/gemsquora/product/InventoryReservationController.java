package com.gemsquora.product;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/inventory/reservations")
public class InventoryReservationController {
    private final InventoryReservationService service;
    public InventoryReservationController(InventoryReservationService service) { this.service = service; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public InventoryReservationService.ReservationResult reserve(@Valid @RequestBody InventoryReservationService.ReserveRequest request) {
        return service.reserve(request);
    }
}
