package com.toyoloco;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import javax.imageio.ImageIO;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.printing.PDFPageable;
import java.awt.print.PrinterJob;
import com.google.zxing.*;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.client.j2se.*;

class Impresion {
    private Graphics2D g;
    static BufferedImage original() throws IOException {var url=Impresion.class.getResource("/yape.png");return url==null?null:ImageIO.read(url);}
    static String leer(BufferedImage img) throws Exception {
        return new com.google.zxing.qrcode.QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(new BufferedImageLuminanceSource(img)))).getText();
    }
    static BufferedImage importar(File f) throws Exception {
        String data=leer(ImageIO.read(f));
        var matriz=new com.google.zxing.qrcode.QRCodeWriter().encode(data,BarcodeFormat.QR_CODE,600,600);
        var result=MatrixToImageWriter.toBufferedImage(matriz);
        if(!data.equals(leer(result)))throw new IOException("No se pudo verificar el QR");
        return result;
    }
    void texto(String s,int x,int y,int size,int max,int style,int align){
        do {
            g.setFont(new Font(style==3?"Georgia":style==4?"Arial Black":"Arial",style>3?0:style,size--));
        } while(g.getFontMetrics().stringWidth(s)>max && size>=11);
        int w=g.getFontMetrics().stringWidth(s);
        if(w>max)throw new IllegalArgumentException("Acorta este texto para imprimirlo: "+s);
        g.drawString(s,x-w*align/2,y);
    }
    void wave(int y){
        g.setStroke(new BasicStroke(1.6f));
        for(int x=34;x<560;x+=24)g.draw(new java.awt.geom.CubicCurve2D.Double(x,y,x+8,y-8,x+16,y+8,x+24,y));
    }
    BufferedImage render(Carta c,BufferedImage qr,int scale){
        var page=new BufferedImage(595*scale,842*scale,BufferedImage.TYPE_BYTE_GRAY);
        g=page.createGraphics();
        try{
            g.scale(scale,scale);g.setColor(Color.WHITE);g.fillRect(0,0,595,842);g.setColor(Color.BLACK);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS,RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            wave(38);texto("TOYO LOCO",298,103,56,510,4,1);
            texto("MENÚ DEL DÍA    /    "+c.fecha().toUpperCase(),298,138,14,510,1,1);
            texto("Entradas",41,193,26,510,3,0);
            texto(c.starter(),42,229,19,512,0,0);wave(256);
            texto("Segundos",41,300,26,510,3,0);
            boolean promo=!c.promo().isBlank();
            int bottom=promo?638:c.pay()?662:793;
            int step=Math.min(54,(bottom-311)/Math.max(1,c.items().size()));
            int y=317+step/2;
            for(var item:c.items()){
                texto(item.name(),42,y,Math.min(19,step-8),393,0,0);
                texto("S/ "+item.price(),553,y,18,105,1,2);
                if(y+step<bottom){
                    g.setStroke(new BasicStroke(.45f));g.drawLine(42,y+step/2-6,553,y+step/2-6);
                }
                y+=step;
            }
            wave(bottom);
            if(promo){
                int width=c.pay()?343:508;
                texto("PROMOCIÓN DEL DÍA",43,677,14,width,1,0);
                texto(c.promo(),42,719,30,width,3,0);
                texto(c.detail(),43,750,16,width,0,0);
                texto("S/ "+c.offer(),42,796,26,width,4,0);
            }else if(c.pay()){
                texto("Paga con Yape",74,738,26,285,3,0);
                texto("Escanea el QR para pagar.",75,772,17,285,0,0);
            }
            if(c.pay()){
                g.drawImage(qr,391,promo?651:676,136,136,null);
                if(promo)texto("Paga con Yape",459,802,13,160,1,1);
            }
            return page;
        }finally{g.dispose();}
    }
    PDDocument pdf(Carta c,BufferedImage qr) throws Exception {
        var img=render(c,qr,4);
        if(c.pay()&&!leer(qr).equals(leer(img.getSubimage(390*4,(c.promo().isBlank()?675:650)*4,138*4,138*4))))
            throw new IOException("No se pudo verificar el QR de la carta.");
        var doc=new PDDocument();
        var page=new PDPage(PDRectangle.A4);doc.addPage(page);
        try(var stream=new PDPageContentStream(doc,page)){
            stream.drawImage(LosslessFactory.createFromImage(doc,img),0,0,PDRectangle.A4.getWidth(),PDRectangle.A4.getHeight());
        }
        return doc;
    }
    void imprimir(Carta c,BufferedImage qr) throws Exception {
        try(var doc=pdf(c,qr)){
            var job=PrinterJob.getPrinterJob();job.setPageable(new PDFPageable(doc));
            if(job.printDialog())job.print();
        }
    }
}
