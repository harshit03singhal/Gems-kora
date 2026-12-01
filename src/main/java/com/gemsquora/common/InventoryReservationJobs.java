package com.gemsquora.common;

import com.gemsquora.product.InventoryReservationService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class InventoryReservationJobs {
    private final InventoryReservationService service;
    public InventoryReservationJobs(InventoryReservationService service) { this.service = service; }
    @Scheduled(fixedDelay = 60000)
    public void expireReservations() { service.expireDue(); }
}
