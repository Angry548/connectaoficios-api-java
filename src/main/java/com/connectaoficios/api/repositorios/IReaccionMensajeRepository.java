package com.connectaoficios.api.repositorios;
import com.connectaoficios.api.modelos.MensajeReaccion;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
public interface IReaccionMensajeRepository extends JpaRepository<MensajeReaccion,Long> {
 Optional<MensajeReaccion> findByMensajeIdAndUsuarioId(Long mensajeId,Integer usuarioId);
 java.util.List<MensajeReaccion> findByMensajeIdOrderByIdAsc(Long mensajeId);
}
