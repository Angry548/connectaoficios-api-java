package com.connectaoficios.api.repositorios;
import com.connectaoficios.api.modelos.EstadoChatUsuario;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
public interface IEstadoChatUsuarioRepository extends JpaRepository<EstadoChatUsuario,Long> {
 Optional<EstadoChatUsuario> findByConversacionIdAndUsuarioId(Long conversacion,Integer usuario);
}
