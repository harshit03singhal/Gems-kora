package com.gemsquora.common;

import com.gemsquora.product.MediaType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.UUID;

@Component
public class LocalMediaStorage {
    public static final long MAX_FILE_SIZE = 20L * 1024 * 1024;
    private final Path directory;

    public LocalMediaStorage(@Value("${app.media.local-directory:./uploads/media}") String directory) {
        this.directory = Path.of(directory).toAbsolutePath().normalize();
    }

    public String store(MultipartFile file, MediaType mediaType) {
        if (file == null || file.isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a non-empty file.");
        if (file.getSize() > MAX_FILE_SIZE) throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Files must be 20 MB or smaller.");
        try {
            byte[] header;
            try (var input = file.getInputStream()) { header = input.readNBytes(16); }
            String extension = validatedExtension(file.getContentType(), mediaType, header);
            Files.createDirectories(directory);
            String filename = UUID.randomUUID() + "." + extension;
            Path destination = resolve(filename);
            try (var input = file.getInputStream()) { Files.copy(input, destination); }
            return filename;
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not store the uploaded media file.");
        }
    }

    public Path resolve(String filename) {
        if (filename == null || !filename.matches("[0-9a-fA-F-]{36}\\.(png|jpg|webp|gif|mp4|webm|mov|pdf)"))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Media file not found.");
        Path result = directory.resolve(filename).normalize();
        if (!result.startsWith(directory)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Media file not found.");
        return result;
    }

    public void delete(String filename) {
        try { Files.deleteIfExists(resolve(filename)); }
        catch (IOException e) { throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not remove the local media file."); }
    }

    public void deleteIfManagedUrl(String url) {
        if (url == null) return;
        int slash = url.lastIndexOf('/');
        String filename = slash >= 0 ? url.substring(slash + 1) : url;
        if (filename.matches("[0-9a-fA-F-]{36}\\.(png|jpg|webp|gif|mp4|webm|mov|pdf)")) delete(filename);
    }

    public String contentType(String filename) {
        String extension = filename.substring(filename.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        return switch (extension) {
            case "png" -> "image/png"; case "jpg" -> "image/jpeg"; case "webp" -> "image/webp"; case "gif" -> "image/gif";
            case "mp4" -> "video/mp4"; case "webm" -> "video/webm"; case "mov" -> "video/quicktime"; case "pdf" -> "application/pdf";
            default -> "application/octet-stream";
        };
    }

    public String publicUrl(String filename, String configuredBase, jakarta.servlet.http.HttpServletRequest request) {
        String base = configuredBase == null || configuredBase.isBlank()
                ? request.getScheme() + "://" + request.getServerName() + ":" + request.getServerPort() + request.getContextPath() + "/api/media"
                : configuredBase.replaceAll("/+$", "");
        return base + "/" + filename;
    }

    private String validatedExtension(String contentType, MediaType type, byte[] bytes) {
        String mime = contentType == null ? "" : contentType.toLowerCase(Locale.ROOT).split(";")[0].trim();
        return switch (type) {
            case IMAGE -> {
                if (mime.equals("image/png") && starts(bytes, 0x89, 0x50, 0x4e, 0x47)) yield "png";
                if (mime.equals("image/jpeg") && starts(bytes, 0xff, 0xd8, 0xff)) yield "jpg";
                if (mime.equals("image/gif") && (ascii(bytes, "GIF87a") || ascii(bytes, "GIF89a"))) yield "gif";
                if (mime.equals("image/webp") && ascii(bytes, "RIFF") && asciiAt(bytes, 8, "WEBP")) yield "webp";
                throw unsupported();
            }
            case VIDEO -> {
                if (mime.equals("video/mp4") && asciiAt(bytes, 4, "ftyp")) yield "mp4";
                if (mime.equals("video/quicktime") && asciiAt(bytes, 4, "ftyp")) yield "mov";
                if (mime.equals("video/webm") && starts(bytes, 0x1a, 0x45, 0xdf, 0xa3)) yield "webm";
                throw unsupported();
            }
            case CERTIFICATE -> {
                if (mime.equals("application/pdf") && ascii(bytes, "%PDF-")) yield "pdf";
                throw unsupported();
            }
        };
    }

    private static boolean starts(byte[] data, int... expected) {
        if (data.length < expected.length) return false;
        for (int i = 0; i < expected.length; i++) if ((data[i] & 0xff) != expected[i]) return false;
        return true;
    }
    private static boolean ascii(byte[] data, String value) { return asciiAt(data, 0, value); }
    private static boolean asciiAt(byte[] data, int offset, String value) {
        if (data.length < offset + value.length()) return false;
        for (int i = 0; i < value.length(); i++) if (data[offset + i] != (byte) value.charAt(i)) return false;
        return true;
    }
    private static ResponseStatusException unsupported() {
        return new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "File contents do not match the selected media type. Supported formats: PNG, JPEG, WebP, GIF, MP4, WebM, MOV and PDF.");
    }
}
