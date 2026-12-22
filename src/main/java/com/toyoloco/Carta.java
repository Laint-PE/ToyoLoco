package com.toyoloco;
import java.util.List;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

record Plato(String name,String price) {}
record Carta(String date,String starter,List<Plato> items,String promo,String detail,String offer,boolean pay) {
    String fecha() {
        return LocalDate.parse(date).format(DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy",Locale.forLanguageTag("es-PE")));
    }
    static String soles(String value) {
        if(!value.matches("[0-9]{1,4}([.,][0-9]{1,2})?")) throw new IllegalArgumentException("Revisa los precios. Ejemplo válido: 13,50");
        var n=new BigDecimal(value.replace(',','.'));
        if(n.signum()<=0) throw new IllegalArgumentException("El precio debe ser mayor que cero.");
        return n.setScale(2).toPlainString();
    }
    public String toString(){return fecha()+"   ·   "+items.size()+" platos   ·   "+items.get(0).name();}
}
