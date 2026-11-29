package tn.esprit.gbb.kyc.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.gbb.kyc.entity.KycDocument;

@Service
public class DocumentStorageService {
    private static final Set<String> EXTENSIONS = Set.of("pdf", "png", "jpg", "jpeg");
    private final Path root;

    public DocumentStorageService(@Value("${microfin.kyc.upload-dir:/data/kyc-uploads}") String directory) {
        root = Path.of(directory).toAbsolutePath().normalize();
    }

    public String store(MultipartFile file) {
        if (file.isEmpty() || file.getSize() > 5 * 1024 * 1024)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Document must be 1 byte to 5 MB");
        String name = safeName(file.getOriginalFilename());
        String extension = name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        if (!EXTENSIONS.contains(extension))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Use PDF, PNG, or JPEG files");
        String key = UUID.randomUUID() + "." + extension;
        try {
            Files.createDirectories(root);
            Files.copy(file.getInputStream(), root.resolve(key), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not store document", e);
        }
        return "kyc/" + key;
    }

    public Resource read(KycDocument document) {
        if (document.storagePath == null || !document.storagePath.startsWith("kyc/"))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Uploaded file not found");
        Path file = root.resolve(document.storagePath.substring(4)).normalize();
        if (!file.startsWith(root) || !Files.isRegularFile(file))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Uploaded file not found");
        return new FileSystemResource(file);
    }

    public void remove(KycDocument document) {
        if (document.storagePath == null || !document.storagePath.startsWith("kyc/")) return;
        Path file = root.resolve(document.storagePath.substring(4)).normalize();
        if (!file.startsWith(root)) return;
        try { Files.deleteIfExists(file); }
        catch (IOException e) { throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
            "Could not delete document", e); }
    }

    public static String safeName(String raw) {
        String name = raw == null ? "" : raw.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).trim();
        if (name.isBlank() || name.length() > 180 || name.contains("\r") || name.contains("\n"))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid file name");
        return name;
    }
}
