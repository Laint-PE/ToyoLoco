package com.toyoloco;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.sql.DriverManager;
import java.io.File;
class CartasTest {
 @Test void cartas() throws Exception {
    var qr=com.google.zxing.client.j2se.MatrixToImageWriter.toBufferedImage(
        new com.google.zxing.qrcode.QRCodeWriter().encode("QR DE PRUEBA",com.google.zxing.BarcodeFormat.QR_CODE,400,400));
    try(var db=new Historial(DriverManager.getConnection("jdbc:h2:mem:prueba"))){
        var anterior=Historial.ejemplos().getFirst();
        var cambio=new Carta(anterior.date(),"Sopa",anterior.items(),"","","20",false);
        db.guardar(anterior);db.guardar(cambio);
        assertEquals(cambio,db.porFecha().get(anterior.date()));
        assertEquals(Historial.ejemplos().size(),db.porFecha().size());
        assertTrue(db.listar().contains(anterior));
        for(var c:Historial.ejemplos()){
            db.guardar(c);assertEquals(c,db.listar().getFirst());
            try(var pdf=new Impresion().pdf(c,qr)){
                assertEquals(1,pdf.getNumberOfPages());
                pdf.save(new File("target/"+c.date()+".pdf"));
            }
        }
    }
    assertEquals("13.50",Carta.soles("13,5"));
    assertThrows(IllegalArgumentException.class,()->Carta.soles("-2"));
 }
}
