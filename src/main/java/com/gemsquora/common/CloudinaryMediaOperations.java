package com.gemsquora.common;

import java.util.Map;

public interface CloudinaryMediaOperations {
    Map<?, ?> sign(Map<String, Object> parameters) throws Exception;
    Map<?, ?> resource(String publicId, String resourceType, String deliveryType) throws Exception;
    Map<?, ?> destroy(String publicId, String resourceType, String deliveryType) throws Exception;
    String privateDownload(String publicId, String format, String resourceType, String deliveryType, long expiresAt) throws Exception;
}
