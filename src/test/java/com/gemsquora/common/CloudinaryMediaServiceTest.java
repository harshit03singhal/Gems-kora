package com.gemsquora.common;

import com.gemsquora.product.MediaRole;
import com.gemsquora.product.MediaType;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class CloudinaryMediaServiceTest {
    private final FakeOperations operations = new FakeOperations();
    private final CloudinaryMediaService service = new CloudinaryMediaService("test-cloud", "public-key", "never-return-this-secret", operations);
    private CloudinaryMediaService.SignatureRequest image(String mime, long size) {
        return new CloudinaryMediaService.SignatureRequest(MediaType.IMAGE, MediaRole.GALLERY, mime, size, "stone.jpg", "Sapphire front", null, null, null, null, false, false);
    }

    @Test void signsServerChosenPublicIdAndRestrictsAllowedFormats() {
        var response = service.sign(42L, image("image/jpeg", 100));
        assertTrue(response.publicId().startsWith("gems-quora/products/42/"));
        assertEquals(List.of("jpg", "jpeg", "png", "webp", "gif"), response.allowedFormats());
        assertEquals("sdk-signature", response.signature());
        assertFalse(response.toString().contains("never-return-this-secret"));
    }

    @Test void rejectsInvalidMimeRoleAndOversizedFileBeforeSigning() {
        assertEquals(415, assertThrows(ResponseStatusException.class, () -> service.sign(42L, image("application/pdf", 100))).getStatusCode().value());
        assertEquals(413, assertThrows(ResponseStatusException.class, () -> service.sign(42L, image("image/jpeg", CloudinaryMediaService.MAX_UPLOAD_BYTES + 1))).getStatusCode().value());
        var badRole = new CloudinaryMediaService.SignatureRequest(MediaType.VIDEO, MediaRole.GALLERY, "video/mp4", 100, "clip.mp4", null, null, null, null, null, false, false);
        assertEquals(400, assertThrows(ResponseStatusException.class, () -> service.sign(42L, badRole)).getStatusCode().value());
        assertEquals(0, operations.signCalls);
    }

    @Test void verifiesCloudinaryAssetMetadataAndRejectsForeignProductAssociation() {
        var request = image("image/jpeg", 100);
        String id = service.sign(42L, request).publicId();
        operations.asset = Map.of("public_id", id, "asset_id", "immutable-asset", "resource_type", "image", "type", "upload",
                "format", "jpg", "bytes", 99, "secure_url", "https://res.cloudinary.com/test/image/upload/stone.jpg");
        var verified = service.verify(42L, request, id);
        assertEquals(99, verified.bytes()); assertEquals("image/jpeg", verified.mimeType());
        assertEquals(400, assertThrows(ResponseStatusException.class, () -> service.verify(43L, request, id)).getStatusCode().value());
    }

    @Test void oversizedOrWrongCloudinaryAssetIsDeletedAndRejected() {
        var request = image("image/jpeg", 100); String id = service.sign(42L, request).publicId();
        operations.asset = Map.of("public_id", id, "asset_id", "oversize", "resource_type", "image", "type", "upload",
                "format", "jpg", "bytes", CloudinaryMediaService.MAX_UPLOAD_BYTES + 1, "secure_url", "https://res.cloudinary.com/test/oversize.jpg");
        assertEquals(415, assertThrows(ResponseStatusException.class, () -> service.verify(42L, request, id)).getStatusCode().value());
        assertEquals(1, operations.destroyCalls);
    }

    @Test void mapsCloudinaryApiFailuresWithoutLeakingProviderDetails() {
        var request = image("image/jpeg", 100); String id = service.sign(42L, request).publicId(); operations.failResource = true;
        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> service.verify(42L, request, id));
        assertEquals(502, error.getStatusCode().value());
        assertFalse(error.getReason().contains("secret"));
    }

    @Test void reportsCloudinaryDisabledWithoutCredentials() {
        CloudinaryMediaService disabled = new CloudinaryMediaService("", "", "", operations);
        assertFalse((Boolean) disabled.configuration().get("cloudinaryConfigured"));
        assertEquals(503, assertThrows(ResponseStatusException.class, () -> disabled.sign(42L, image("image/jpeg", 10))).getStatusCode().value());
    }

    private static class FakeOperations implements CloudinaryMediaOperations {
        Map<?, ?> asset = Map.of(); int signCalls; int destroyCalls; boolean failResource;
        public Map<?, ?> sign(Map<String, Object> parameters) { signCalls++; return Map.of("api_key", "public-key", "signature", "sdk-signature"); }
        public Map<?, ?> resource(String id, String resource, String delivery) throws Exception { if (failResource) throw new Exception("private provider detail"); return asset; }
        public Map<?, ?> destroy(String id, String resource, String delivery) { destroyCalls++; return Map.of("result", "ok"); }
        public String privateDownload(String id, String format, String resource, String delivery, long expiry) { return "https://api.cloudinary.com/temporary"; }
    }
}
