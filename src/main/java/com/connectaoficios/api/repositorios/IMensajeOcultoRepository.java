package com.connectaoficios.api.repositorios;
import com.connectaoficios.api.modelos.MensajeOculto;
import org.springframework.data.jpa.repository.JpaRepository;
public interface IMensajeOcultoRepository extends JpaRepository<MensajeOculto,Long> {
 boolean existsByMensajeIdAndUsuarioId(Long mensaje,Integer usuario);
}
