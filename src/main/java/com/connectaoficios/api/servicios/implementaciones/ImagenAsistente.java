package com.connectaoficios.api.servicios.implementaciones;

import com.connectaoficios.api.dtos.asistente.ConsultaAsistente;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;

final class ImagenAsistente {
    private static final int LADO = 1280;

    private ImagenAsistente() {}

    static byte[] preparar(ConsultaAsistente.Imagen imagen) {
        try {
            byte[] bytes = Base64.getDecoder().decode(imagen.datos());
            if (bytes.length < 4 || bytes[0] != (byte) 0xff || bytes[1] != (byte) 0xd8
                    || bytes[bytes.length - 2] != (byte) 0xff || bytes[bytes.length - 1] != (byte) 0xd9) {
                throw invalida();
            }
            var lector = ImageIO.getImageReadersByFormatName("JPEG").next();
            BufferedImage original;
            try (var entrada = new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
                lector.setInput(entrada, true, true);
                int ancho = lector.getWidth(0), alto = lector.getHeight(0);
                if (ancho < 1 || alto < 1 || (long) ancho * alto > 50_000_000L) throw invalida();
                var parametros = lector.getDefaultReadParam();
                int paso = Math.max(1, Math.max(ancho, alto) / LADO);
                parametros.setSourceSubsampling(paso, paso, 0, 0);
                lector.addIIOReadWarningListener((fuente, aviso) -> { throw invalida(); });
                original = lector.read(0, parametros);
            } finally {
                lector.dispose();
            }
            double escala = Math.min(1d, (double) LADO / Math.max(original.getWidth(), original.getHeight()));
            var limpia = new BufferedImage(Math.max(1, (int) Math.round(original.getWidth() * escala)),
                    Math.max(1, (int) Math.round(original.getHeight() * escala)), BufferedImage.TYPE_INT_RGB);
            var dibujo = limpia.createGraphics();
            try {
                dibujo.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                dibujo.drawImage(original, 0, 0, limpia.getWidth(), limpia.getHeight(), null);
            } finally {
                dibujo.dispose();
            }
            var salida = new ByteArrayOutputStream();
            var escritor = ImageIO.getImageWritersByFormatName("JPEG").next();
            try (var destino = new MemoryCacheImageOutputStream(salida)) {
                escritor.setOutput(destino);
                var parametros = escritor.getDefaultWriteParam();
                parametros.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                parametros.setCompressionQuality(0.82f);
                escritor.write(null, new IIOImage(limpia, null, null), parametros);
                destino.flush();
            } finally {
                escritor.dispose();
            }
            return salida.toByteArray();
        } catch (IOException | IllegalArgumentException ex) {
            throw invalida();
        }
    }

    private static AsistenteService.Fallo invalida() {
        return new AsistenteService.Fallo(400, "La fotografía debe ser un JPEG válido y de tamaño compatible.");
    }
}
