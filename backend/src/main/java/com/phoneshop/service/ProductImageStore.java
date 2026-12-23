package com.phoneshop.service;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;

import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Component
public class ProductImageStore {
    public static final String PREFIX = "/api/product-images/";
    private static final Pattern NAME = Pattern.compile("[a-f0-9]{32}\\.(png|jpg)");
    private final Path root;

    public ProductImageStore(@Value("${app.product-images.dir}") String directory) {
        root = Path.of(directory).toAbsolutePath().normalize();
    }

    static BufferedImage decode(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tệp ảnh trống");
        }
        if (file.getSize() > 5L * 1024 * 1024) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Ảnh vượt quá 5 MB");
        }
        try (var stream = file.getInputStream(); var input = new MemoryCacheImageInputStream(stream)) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw invalidImage();
            var reader = readers.next();
            try {
                if (!Set.of("JPEG", "PNG", "WEBP").contains(reader.getFormatName().toUpperCase(java.util.Locale.ROOT))) {
                    throw invalidImage();
                }
                reader.setInput(input, true, true);
                int w = reader.getWidth(0);
                int h = reader.getHeight(0);
                if (w <= 0 || h <= 0 || w > 6000 || h > 6000 || (long) w * h > 12_000_000) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Kích thước ảnh vượt giới hạn");
                }
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        } catch (ResponseStatusException e) {
            throw e;
        } catch (IOException | RuntimeException e) {
            throw invalidImage();
        }
    }

    private static ResponseStatusException invalidImage() {
        return new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Cần ảnh JPEG, PNG hoặc WebP hợp lệ");
    }

    String save(MultipartFile file) {
        var image = decode(file);
        String format = image.getColorModel().hasAlpha() ? "png" : "jpg";
        String name = UUID.randomUUID().toString().replace("-", "") + "." + format;
        Path target = root.resolve(name);
        try {
            Files.createDirectories(root);
            Files.createFile(target);
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCompletion(int status) {
                    if (status == STATUS_ROLLED_BACK) remove(target);
                }
            });
            try (var out = Files.newOutputStream(target)) {
                if (!ImageIO.write(image, format, out)) throw new IOException("Image encoder unavailable");
            }
            return PREFIX + name;
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Không lưu được ảnh", e);
        } finally {
            image.flush();
        }
    }

    public FileSystemResource read(String name) {
        if (!NAME.matcher(name).matches() || !Files.isRegularFile(root.resolve(name), LinkOption.NOFOLLOW_LINKS)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy ảnh");
        }
        return new FileSystemResource(root.resolve(name));
    }

    void deleteAfterCommit(String url) {
        if (!url.startsWith(PREFIX)) return;
        String name = url.substring(PREFIX.length());
        if (!NAME.matcher(name).matches()) return;
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCommit() {
                remove(root.resolve(name));
            }
        });
    }

    private void remove(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            LoggerFactory.getLogger(ProductImageStore.class).warn("Không xóa được ảnh {}", path.getFileName(), e);
        }
    }
}
