package com.phoneshop.service;

import java.awt.Color;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.ImageIO;
import org.springframework.web.multipart.MultipartFile;

public final class ReviewImage {
    private ReviewImage() {}

    public static byte[] encode(MultipartFile file) {
        var source = ProductImageStore.decode(file);
        double scale = Math.min(1, 1600.0 / Math.max(source.getWidth(), source.getHeight()));
        var output = new BufferedImage(Math.max(1,(int)(source.getWidth()*scale)),
                Math.max(1,(int)(source.getHeight()*scale)), BufferedImage.TYPE_INT_RGB);
        var graphics = output.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.drawImage(source,0,0,output.getWidth(),output.getHeight(),Color.WHITE,null);
        } finally {
            graphics.dispose();
        }
        try (var out = new ByteArrayOutputStream()) {
            if (!ImageIO.write(output,"jpeg",out)) throw new IOException("JPEG encoder unavailable");
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Không thể xử lý ảnh.", e);
        }
    }
}