package com.connectaoficios.api.servicios.implementaciones;
import com.connectaoficios.api.modelos.*;import com.connectaoficios.api.repositorios.IEnlaceMensajeRepository;
import org.junit.jupiter.api.Test;import static org.mockito.Mockito.*;import static org.junit.jupiter.api.Assertions.*;
class EnlaceMensajeServiceTest {
 @Test void detectaSoloHttpYDeduplica(){var repo=mock(IEnlaceMensajeRepository.class);var servicio=new EnlaceMensajeService(repo);var m=new Mensaje();m.setContenido("https://example.com https://example.com http://ejemplo.com/ruta javascript:https://evil.test file:///tmp");servicio.guardar(m);var captor=org.mockito.ArgumentCaptor.forClass(EnlaceMensaje.class);verify(repo,times(2)).save(captor.capture());assertEquals("https://example.com",captor.getAllValues().get(0).getUrl());assertEquals("http://ejemplo.com/ruta",captor.getAllValues().get(1).getUrl());}
}
