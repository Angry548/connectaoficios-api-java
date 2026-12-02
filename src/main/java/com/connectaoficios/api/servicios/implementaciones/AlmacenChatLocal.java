package com.connectaoficios.api.servicios.implementaciones;

import com.connectaoficios.api.excepciones.ReglaNegocioException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

@Component
@Profile("local")
public class AlmacenChatLocal {
    private static final Logger LOG = LoggerFactory.getLogger(AlmacenChatLocal.class);
    private static final String PREFIJO = "local:";

    private final Path directorio;

    public AlmacenChatLocal(@Value("${app.chat.directorio-local}") String directorio) {
        this.directorio = Path.of(directorio).toAbsolutePath().normalize();
    }

    String nuevaReferencia() {
        return PREFIJO + UUID.randomUUID();
    }

    void subir(String referencia, byte[] datos) {
        try {
            Files.createDirectories(directorio);
            Files.write(archivo(referencia), datos, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        } catch (IOException | SecurityException e) {
            LOG.warn("No se pudo escribir un adjunto de chat local ({})", e.getClass().getSimpleName());
            throw new ReglaNegocioException("No se pudo almacenar el adjunto");
        }
    }

    byte[] descargar(String referencia, int tamanoEsperado) {
        try (var entrada = Files.newInputStream(archivo(referencia), LinkOption.NOFOLLOW_LINKS)) {
            byte[] datos = entrada.readNBytes(tamanoEsperado + 1);
            if (datos.length != tamanoEsperado) throw new IOException("Tamaño de adjunto inesperado");
            return datos;
        } catch (IOException | SecurityException e) {
            LOG.warn("No se pudo leer un adjunto de chat local ({})", e.getClass().getSimpleName());
            throw new ReglaNegocioException("No se pudo descargar el adjunto");
        }
    }

    void eliminar(String referencia) {
        try {
            Files.deleteIfExists(archivo(referencia));
        } catch (IOException | SecurityException e) {
            LOG.warn("No se pudo limpiar un adjunto de chat local ({})", e.getClass().getSimpleName());
        }
    }

    private Path archivo(String referencia) {
        if (referencia != null && referencia.startsWith(PREFIJO)) {
            String identificador = referencia.substring(PREFIJO.length());
            try {
                String nombre = UUID.fromString(identificador).toString();
                if (nombre.equals(identificador)) return directorio.resolve(nombre);
            } catch (IllegalArgumentException ignored) {
                // Solo se admiten las referencias generadas por este almacén.
            }
        }
        throw new ReglaNegocioException("Referencia de adjunto local no válida");
    }
}
