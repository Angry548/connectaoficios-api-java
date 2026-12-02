package com.connectaoficios.api.servicios.implementaciones;
import com.connectaoficios.api.dtos.comun.PaginaSalida;
import com.connectaoficios.api.dtos.mensaje.RecursoChatSalida;
import com.connectaoficios.api.excepciones.*;
import com.connectaoficios.api.repositorios.IConversacionRepository;
import jakarta.persistence.EntityManager;
import java.sql.Timestamp;import java.time.LocalDateTime;import java.util.Locale;
import org.springframework.data.domain.PageImpl;import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;import org.springframework.stereotype.Service;import org.springframework.transaction.annotation.Transactional;
@Service
public class RecursoChatService {
 private final EntityManager em;private final IConversacionRepository conversaciones;
 public RecursoChatService(EntityManager em,IConversacionRepository conversaciones){this.em=em;this.conversaciones=conversaciones;}
 private static final String VISIBLE=" m.conversacion_id=:conv and m.eliminado_para_todos=false and not exists (select 1 from mensajes_ocultos_usuario o where o.mensaje_id=m.id and o.usuario_id=:usuario) and not exists (select 1 from estado_chat_usuario e where e.conversacion_id=m.conversacion_id and e.usuario_id=:usuario and m.id<=e.ocultar_hasta_mensaje_id) ";
 private static final String ADJUNTOS="select a.id as id,m.id as mensaje_id,case when a.tipo_adjunto='IMAGE' then 'IMAGEN' else 'DOCUMENTO' end as tipo,a.nombre_original as nombre,a.mime_type as mime,a.tamano_bytes as tamano,null as url,m.fecha_envio as fecha,m.remitente_id as remitente from adjuntos_mensaje a join mensajes m on m.id=a.mensaje_id where "+VISIBLE+" and a.tipo_adjunto in ('IMAGE','DOCUMENT')";
 private static final String ENLACES="select e.id as id,m.id as mensaje_id,'ENLACE' as tipo,null as nombre,null as mime,null as tamano,e.url as url,m.fecha_envio as fecha,m.remitente_id as remitente from enlaces_mensaje e join mensajes m on m.id=e.mensaje_id where "+VISIBLE;
 @Transactional(readOnly=true) public PaginaSalida<RecursoChatSalida> consultar(Long id,Integer usuario,String tipo,int pagina,int tamanio){
  var c=conversaciones.findById(id).orElseThrow(()->new RecursoNoEncontradoException("Conversacion no encontrada"));
  if(usuario==null||(!usuario.equals(c.getClienteId())&&!usuario.equals(c.getTrabajadorId())))throw new AccessDeniedException("Acceso denegado");
  String t=tipo==null?"TODOS":tipo.toUpperCase(Locale.ROOT);
  String sql=switch(t){case "TODOS"->ADJUNTOS+" union all "+ENLACES;case "IMAGEN"->ADJUNTOS+" and a.tipo_adjunto='IMAGE'";case "DOCUMENTO"->ADJUNTOS+" and a.tipo_adjunto='DOCUMENT'";case "ENLACE"->ENLACES;default->throw new ReglaNegocioException("Tipo de recurso invalido");};
  int page=Math.max(0,pagina),size=Math.max(1,Math.min(100,tamanio));var pageable=PageRequest.of(page,size);
  var count=em.createNativeQuery("select count(*) from ("+sql+") recursos").setParameter("conv",id).setParameter("usuario",usuario);
  long total=((Number)count.getSingleResult()).longValue();
  var query=em.createNativeQuery("select * from ("+sql+") recursos order by fecha desc,mensaje_id desc,tipo asc,id desc").setParameter("conv",id).setParameter("usuario",usuario).setFirstResult(Math.toIntExact(pageable.getOffset())).setMaxResults(size);
  @SuppressWarnings("unchecked") java.util.List<Object[]> rows=query.getResultList();
  var items=rows.stream().map(r->new RecursoChatSalida(((Number)r[0]).longValue(),((Number)r[1]).longValue(),(String)r[2],(String)r[3],(String)r[4],r[5]==null?null:((Number)r[5]).longValue(),(String)r[6],r[7] instanceof LocalDateTime dt?dt:((Timestamp)r[7]).toLocalDateTime(),((Number)r[8]).intValue())).toList();
  return PaginaSalida.desde(new PageImpl<>(items,pageable,total));
 }
}
