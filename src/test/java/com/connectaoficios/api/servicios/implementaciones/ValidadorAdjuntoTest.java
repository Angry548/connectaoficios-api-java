package com.connectaoficios.api.servicios.implementaciones;
import com.connectaoficios.api.enums.TipoMensaje;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import static org.junit.jupiter.api.Assertions.*;
class ValidadorAdjuntoTest {
 private final ValidadorAdjunto v=new ValidadorAdjunto(5*1024*1024);
 @Test void validaPdf(){assertNotNull(v.validar(new MockMultipartFile("archivo","doc.pdf","application/pdf","%PDF-12345678".getBytes()),TipoMensaje.DOCUMENT));}
 @Test void validaPng(){byte[] b={(byte)137,80,78,71,13,10,26,10,0,0,0,0};assertEquals(12,v.validar(new MockMultipartFile("archivo","x.png","image/png",b),TipoMensaje.IMAGE).length);}
 @Test void rechazaExtensionMimeContenidoYTamanio(){
  assertThrows(RuntimeException.class,()->v.validar(new MockMultipartFile("a","x.exe","application/pdf","%PDF-12345678".getBytes()),TipoMensaje.DOCUMENT));
  assertThrows(RuntimeException.class,()->v.validar(new MockMultipartFile("a","x.pdf","image/png","%PDF-12345678".getBytes()),TipoMensaje.DOCUMENT));
  assertThrows(RuntimeException.class,()->v.validar(new MockMultipartFile("a","x.pdf","application/pdf","no es un pdf".getBytes()),TipoMensaje.DOCUMENT));
  assertThrows(RuntimeException.class,()->v.validar(new MockMultipartFile("a","x.pdf","application/pdf",new byte[5*1024*1024+1]),TipoMensaje.DOCUMENT));
 }
 @Test void aceptaJpgYJpeg(){byte[] jpg={(byte)255,(byte)216,(byte)255,0,0,0,0,0,0,0,0,0};for(String nombre: new String[]{"a.jpg","b.jpeg"}) assertEquals(12,v.validar(new MockMultipartFile("archivo",nombre,"image/jpeg",jpg),TipoMensaje.IMAGE).length);}
 @Test void aceptaWebp(){byte[] webp={82,73,70,70,0,0,0,0,87,69,66,80};assertEquals(12,v.validar(new MockMultipartFile("archivo","a.webp","image/webp",webp),TipoMensaje.IMAGE).length);}
 @Test void rechazaArchivoVacio(){assertThrows(RuntimeException.class,()->v.validar(new MockMultipartFile("archivo","a.pdf","application/pdf",new byte[0]),TipoMensaje.DOCUMENT));}
 @Test void aceptaDocumentosDeTextoYOfficeBinario(){
  for(String[] dato:new String[][]{{"a.txt","text/plain","hola"},{"a.csv","text/csv","a,b"},{"a.rtf","application/rtf","{\\rtf1 hola}"}})
   assertNotNull(v.validar(new MockMultipartFile("a",dato[0],dato[1],dato[2].getBytes(java.nio.charset.StandardCharsets.UTF_8)),TipoMensaje.DOCUMENT));
  for(String[] dato:new String[][]{{"a.doc","application/msword","WordDocument"},{"a.xls","application/vnd.ms-excel","Workbook"},{"a.ppt","application/vnd.ms-powerpoint","PowerPoint Document"}}){
   var out=new java.io.ByteArrayOutputStream();try(var fs=new org.apache.poi.poifs.filesystem.POIFSFileSystem()){fs.createDocument(new java.io.ByteArrayInputStream(new byte[]{1,2,3}),dato[2]);fs.writeFilesystem(out);}catch(java.io.IOException ex){throw new RuntimeException(ex);}
   assertNotNull(v.validar(new MockMultipartFile("a",dato[0],dato[1],out.toByteArray()),TipoMensaje.DOCUMENT));
  }

 }
 @Test void aceptaOfficeZipConEstructura() throws Exception {
  for(String[] dato:new String[][]{{"docx","application/vnd.openxmlformats-officedocument.wordprocessingml.document","word/document.xml"},{"xlsx","application/vnd.openxmlformats-officedocument.spreadsheetml.sheet","xl/workbook.xml"},{"pptx","application/vnd.openxmlformats-officedocument.presentationml.presentation","ppt/presentation.xml"}}){
   var out=new java.io.ByteArrayOutputStream();try(var zip=new java.util.zip.ZipOutputStream(out)){for(String ruta:new String[]{"[Content_Types].xml",dato[2]}){zip.putNextEntry(new java.util.zip.ZipEntry(ruta));String clase=switch(dato[0]){case "docx"->"wordprocessingml.document";case "xlsx"->"spreadsheetml.sheet";default->"presentationml.presentation";};String xml="<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\"><Override PartName=\"/"+dato[2]+"\" ContentType=\"application/vnd.openxmlformats-officedocument."+clase+".main+xml\"/></Types>";zip.write((ruta.equals("[Content_Types].xml")?xml:"<x/>").getBytes(java.nio.charset.StandardCharsets.UTF_8));zip.closeEntry();}}
   assertNotNull(v.validar(new MockMultipartFile("a","a."+dato[0],dato[1],out.toByteArray()),TipoMensaje.DOCUMENT));
  }
 }
 @Test void rechazaNombresConControlYTiposEjecutables(){assertThrows(RuntimeException.class,()->v.validar(new MockMultipartFile("a","a.exe","application/pdf","%PDF-12345678".getBytes()),TipoMensaje.DOCUMENT));assertThrows(RuntimeException.class,()->v.validar(new MockMultipartFile("a","a\n.pdf","application/pdf","%PDF-12345678".getBytes()),TipoMensaje.DOCUMENT));}
 @Test void oleRechazaTipoIncorrectoYMacros() throws Exception {
  var out=new java.io.ByteArrayOutputStream();try(var fs=new org.apache.poi.poifs.filesystem.POIFSFileSystem()){fs.createDocument(new java.io.ByteArrayInputStream(new byte[]{1}),"WordDocument");fs.writeFilesystem(out);}
  byte[] documento=out.toByteArray();assertThrows(RuntimeException.class,()->v.validar(new MockMultipartFile("a","x.xls","application/vnd.ms-excel",documento),TipoMensaje.DOCUMENT));
  out=new java.io.ByteArrayOutputStream();try(var fs=new org.apache.poi.poifs.filesystem.POIFSFileSystem()){fs.createDocument(new java.io.ByteArrayInputStream(new byte[]{1}),"WordDocument");fs.createDirectory("VBA");fs.writeFilesystem(out);}
  byte[] macros=out.toByteArray();assertThrows(RuntimeException.class,()->v.validar(new MockMultipartFile("a","x.doc","application/msword",macros),TipoMensaje.DOCUMENT));
 }
}
