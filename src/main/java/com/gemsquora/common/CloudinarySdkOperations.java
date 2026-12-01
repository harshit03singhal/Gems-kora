package com.gemsquora.common;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.util.*;

@Component
public class CloudinarySdkOperations implements CloudinaryMediaOperations {
    private final Cloudinary cloudinary;
    public CloudinarySdkOperations(@Value("${app.cloudinary.cloud-name:}") String cloudName,
                                   @Value("${app.cloudinary.api-key:}") String apiKey,
                                   @Value("${app.cloudinary.api-secret:}") String apiSecret) {
        this.cloudinary = cloudName == null || cloudName.isBlank() || apiKey == null || apiKey.isBlank() || apiSecret == null || apiSecret.isBlank()
                ? null : new Cloudinary(ObjectUtils.asMap("cloud_name", cloudName.trim(), "api_key", apiKey.trim(), "api_secret", apiSecret.trim(), "secure", true));
    }
    private Cloudinary client() { if (cloudinary == null) throw new IllegalStateException("Cloudinary is not configured"); return cloudinary; }
    @Override public Map<?, ?> sign(Map<String, Object> params) { Map<String,Object> signed=new LinkedHashMap<>(params);client().signRequest(signed,Collections.emptyMap());return signed; }
    @Override public Map<?, ?> resource(String publicId,String resourceType,String deliveryType)throws Exception{return client().api().resource(publicId,ObjectUtils.asMap("resource_type",resourceType,"type",deliveryType));}
    @Override public Map<?, ?> destroy(String publicId,String resourceType,String deliveryType)throws Exception{return client().uploader().destroy(publicId,ObjectUtils.asMap("resource_type",resourceType,"type",deliveryType,"invalidate",true));}
    @Override public String privateDownload(String publicId,String format,String resourceType,String deliveryType,long expiresAt)throws Exception{return client().privateDownload(publicId,format,ObjectUtils.asMap("resource_type",resourceType,"type",deliveryType,"expires_at",expiresAt,"attachment",true));}
}
