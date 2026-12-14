package com.carcasbla.tienda.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Guarda las imagenes que se suben desde el panel de administracion.
 * El destino por defecto es ./data/img, servido bajo /img/**.
 */
@Service
public class ImageStorageService {

    private static final Set<String> ALLOWED_EXTENSIONS =
            Set.of("jpg", "jpeg", "png", "gif", "webp", "svg", "ico");

    private final Path uploadDir;

    public ImageStorageService(@Value("${app.upload-dir:./data/img}") String uploadDir) throws IOException {
        this.uploadDir = Paths.get(uploadDir).toAbsolutePath().normalize();
        Files.createDirectories(this.uploadDir);
    }

    /**
     * @return el nombre del fichero guardado o {@code null} si no se ha subido nada.
     */
    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }

        String original = StringUtils.cleanPath(
                file.getOriginalFilename() == null ? "imagen" : file.getOriginalFilename());
        String extension = StringUtils.getFilenameExtension(original);
        extension = extension == null ? "" : extension.toLowerCase(Locale.ROOT);

        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException(
                    "Formato de imagen no permitido. Usa jpg, jpeg, png, gif, webp, svg o ico.");
        }

        String filename = UUID.randomUUID().toString().replace("-", "") + "." + extension;

        try (InputStream input = file.getInputStream()) {
            Files.copy(input, uploadDir.resolve(filename), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo guardar la imagen: " + e.getMessage(), e);
        }

        return filename;
    }

    public void delete(String filename) {
        if (!StringUtils.hasText(filename)) {
            return;
        }
        try {
            Files.deleteIfExists(uploadDir.resolve(filename).normalize());
        } catch (IOException ignored) {
            // Si no se puede borrar la imagen no bloqueamos la operacion.
        }
    }
}
