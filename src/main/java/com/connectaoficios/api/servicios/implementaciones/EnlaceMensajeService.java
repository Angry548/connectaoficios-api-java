package com.connectaoficios.api.servicios.implementaciones;
import com.connectaoficios.api.modelos.*;
import com.connectaoficios.api.repositorios.IEnlaceMensajeRepository;
import java.net.URI;import java.nio.charset.StandardCharsets;import java.security.MessageDigest;import java.util.HexFormat;import java.util.LinkedHashSet;import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
@Service
public class EnlaceMensajeService {
 private static final Pattern URL=Pattern.compile("(?i)(?<![a-z0-9_:/])https?://[^\\s<>\"']+");
 private final IEnlaceMensajeRepository repo;
 public EnlaceMensajeService(IEnlaceMensajeRepository repo){this.repo=repo;}
 public void guardar(Mensaje mensaje){
  if(mensaje.getContenido()==null)return;
  var encontrados=new LinkedHashSet<String>();var matcher=URL.matcher(mensaje.getContenido());
  while(matcher.find()){
   String url=matcher.group().replaceFirst("[.,;!?]+$","");
   try{var u=URI.create(url);if(u.getHost()!=null&&u.getUserInfo()==null&&url.length()<=2048)encontrados.add(url);}catch(IllegalArgumentException ignored){}
  }
  for(String url:encontrados){try{var e=new EnlaceMensaje();e.setMensaje(mensaje);e.setUrl(url);e.setUrlHash(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(url.getBytes(StandardCharsets.UTF_8))));repo.save(e);}catch(java.security.NoSuchAlgorithmException ex){throw new IllegalStateException(ex);}}
 }
}
