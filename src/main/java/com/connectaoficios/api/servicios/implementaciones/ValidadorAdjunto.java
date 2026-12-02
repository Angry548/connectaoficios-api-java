package com.connectaoficios.api.servicios.implementaciones;

import com.connectaoficios.api.enums.TipoMensaje;
import com.connectaoficios.api.excepciones.ReglaNegocioException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipInputStream;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

@Component
public class ValidadorAdjunto {
 private final long maxImagen, maxDocumento;
 private static final Map<String,String> MIME=Map.ofEntries(
  Map.entry("pdf","application/pdf"),Map.entry("doc","application/msword"),Map.entry("xls","application/vnd.ms-excel"),Map.entry("ppt","application/vnd.ms-powerpoint"),
  Map.entry("docx","application/vnd.openxmlformats-officedocument.wordprocessingml.document"),Map.entry("xlsx","application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),Map.entry("pptx","application/vnd.openxmlformats-officedocument.presentationml.presentation"),
  Map.entry("txt","text/plain"),Map.entry("csv","text/csv"),Map.entry("rtf","application/rtf"),Map.entry("odt","application/vnd.oasis.opendocument.text"),Map.entry("ods","application/vnd.oasis.opendocument.spreadsheet"),Map.entry("odp","application/vnd.oasis.opendocument.presentation"));
 @Autowired public ValidadorAdjunto(@Value("${app.chat.max-imagen-bytes:5242880}") long imagen,@Value("${app.chat.max-documento-bytes:5242880}") long documento){this.maxImagen=imagen;this.maxDocumento=documento;}
 public ValidadorAdjunto(long maximo){this(maximo,maximo);}
 public byte[] validar(MultipartFile archivo,TipoMensaje tipo){
  if(tipo!=TipoMensaje.IMAGE&&tipo!=TipoMensaje.DOCUMENT)throw error();
  long maximo=tipo==TipoMensaje.IMAGE?maxImagen:maxDocumento;
  if(archivo==null||archivo.isEmpty()||archivo.getSize()>maximo)throw error();
  String nombre=archivo.getOriginalFilename();
  if(nombre==null||nombre.isBlank()||nombre.length()>255||nombre.matches(".*[\\\\/\\p{Cntrl}].*")||nombre.endsWith("."))throw error();
  int punto=nombre.lastIndexOf('.');if(punto<=0)throw error();
  String ext=nombre.substring(punto+1).toLowerCase(Locale.ROOT),mime=archivo.getContentType();
  boolean imagen=tipo==TipoMensaje.IMAGE;
  String esperado=imagen?switch(ext){case "jpg","jpeg"->"image/jpeg";case "png"->"image/png";case "webp"->"image/webp";default->null;}:MIME.get(ext);
  if(esperado==null||!esperado.equalsIgnoreCase(mime))throw error();
  try{
   byte[] b=archivo.getBytes();if(b.length==0||b.length>maximo)throw error();
   boolean valido=switch(ext){
    case "jpg","jpeg"->inicio(b,255,216,255);
    case "png"->inicio(b,137,80,78,71,13,10,26,10);
    case "webp"->b.length>=12&&inicio(b,82,73,70,70)&&b[8]==87&&b[9]==69&&b[10]==66&&b[11]==80;
    case "pdf"->inicio(b,37,80,68,70,45);
    case "doc","xls","ppt"->oficinaOle(b,ext);
    case "rtf"->inicio(b,123,92,114,116,102);
    case "txt","csv"->texto(b);
    case "docx","xlsx","pptx","odt","ods","odp"->oficinaZip(b,ext);
    default->false;
   };
   if(!valido)throw error();return b;
  }catch(IOException e){throw error();}
 }
 private static ReglaNegocioException error(){return new ReglaNegocioException("Archivo, nombre, tipo o tamano no permitido");}
 private static boolean inicio(byte[] b,int... firma){if(b.length<firma.length)return false;for(int i=0;i<firma.length;i++)if((b[i]&255)!=firma[i])return false;return true;}
 private static boolean texto(byte[] b){try{for(byte v:b)if(v==0)return false;StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(b));return true;}catch(Exception e){return false;}}
 private static boolean oficinaOle(byte[] b,String ext){
  if(!inicio(b,208,207,17,224,161,177,26,225))return false;
  try(var fs=new org.apache.poi.poifs.filesystem.POIFSFileSystem(new ByteArrayInputStream(b))){
   var root=fs.getRoot();
   boolean tipo=switch(ext){case "doc"->root.hasEntry("WordDocument");case "xls"->root.hasEntry("Workbook")||root.hasEntry("Book");case "ppt"->root.hasEntry("PowerPoint Document");default->false;};
   return tipo && !contieneMacros(root,0);
  }catch(IOException|RuntimeException ex){return false;}
 }
 private static boolean contieneMacros(org.apache.poi.poifs.filesystem.DirectoryEntry dir,int profundidad){
  if(profundidad>64)return true;
  for(var entry:dir){String nombre=entry.getName().toLowerCase(Locale.ROOT);
   if(nombre.equals("vba")||nombre.equals("_vba_project")||nombre.equals("macros")||nombre.equals("objectpool"))return true;
   if(entry.isDirectoryEntry()&&contieneMacros((org.apache.poi.poifs.filesystem.DirectoryEntry)entry,profundidad+1))return true;
  }
  return false;
 }
 private static boolean contenidoOoxml(byte[] xml,String principal,String ext){
  String esperado=switch(ext){
   case "docx"->"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml";
   case "xlsx"->"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml";
   case "pptx"->"application/vnd.openxmlformats-officedocument.presentationml.presentation.main+xml";
   default->null;
  };
  if(esperado==null)return false;
  try{
   var f=javax.xml.parsers.DocumentBuilderFactory.newInstance();f.setNamespaceAware(true);
   f.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
   f.setFeature("http://xml.org/sax/features/external-general-entities",false);
   f.setFeature("http://xml.org/sax/features/external-parameter-entities",false);
   f.setXIncludeAware(false);f.setExpandEntityReferences(false);
   var doc=f.newDocumentBuilder().parse(new ByteArrayInputStream(xml));
   var nodes=doc.getElementsByTagNameNS("http://schemas.openxmlformats.org/package/2006/content-types","Override");
   boolean encontrado=false;
   for(int i=0;i<nodes.getLength();i++){
    var e=(org.w3c.dom.Element)nodes.item(i);String tipo=e.getAttribute("ContentType");String t=tipo.toLowerCase(Locale.ROOT);
    if(t.contains("macroenabled")||t.contains("vbaproject")||t.contains("activex"))return false;
    if(e.getAttribute("PartName").equals("/"+principal)&&tipo.equals(esperado))encontrado=true;
   }
   return encontrado;
  }catch(Exception ex){return false;}
 }
 private static boolean oficinaZip(byte[] b,String ext){
  if(!inicio(b,80,75,3,4))return false;
  boolean tipos=false,principal=false;long total=0;int entradas=0;var nombres=new java.util.HashSet<String>();
  String principalEsperado=switch(ext){case "docx"->"word/document.xml";case "xlsx"->"xl/workbook.xml";case "pptx"->"ppt/presentation.xml";default->"content.xml";};
  try(var zip=new ZipInputStream(new ByteArrayInputStream(b))){
   java.util.zip.ZipEntry e;byte[] buffer=new byte[8192];
   while((e=zip.getNextEntry())!=null){
    if(++entradas>10000)return false;String nombre=e.getName().toLowerCase(Locale.ROOT);if(!nombres.add(nombre))return false;
    if(nombre.startsWith("/")||nombre.contains("../")||nombre.contains("\\")||nombre.contains("vbaproject")||nombre.contains("/embeddings/")||nombre.contains("/activex/")||nombre.startsWith("scripts/")||nombre.startsWith("basic/"))return false;
    if(nombre.equals(principalEsperado))principal=true;
    java.io.ByteArrayOutputStream captura=(nombre.equals("mimetype")||nombre.equals("[content_types].xml"))?new java.io.ByteArrayOutputStream():null;
    int n;while((n=zip.read(buffer))!=-1){total+=n;if(total>100L*1024*1024)return false;if(captura!=null){if(captura.size()+n>1048576)return false;captura.write(buffer,0,n);}}
    if(captura!=null && nombre.equals("mimetype") && MIME.get(ext).equals(captura.toString(StandardCharsets.US_ASCII)))tipos=true;
    if(captura!=null && nombre.equals("[content_types].xml"))tipos=contenidoOoxml(captura.toByteArray(),principalEsperado,ext);
   }
   return tipos&&principal;
  }catch(IOException | RuntimeException ex){return false;}
 }
}
