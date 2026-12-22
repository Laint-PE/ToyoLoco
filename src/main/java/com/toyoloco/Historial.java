package com.toyoloco;
import java.sql.*;
import java.nio.file.*;
import java.util.*;
import com.google.gson.Gson;
import java.nio.charset.StandardCharsets;

class Historial implements AutoCloseable {
    private final Connection db;
    private final Gson gson=new Gson();
    static final Path carpeta=Path.of(System.getProperty("user.home"),"ToyoLocoDatos");
    static Historial local() throws Exception {
        Files.createDirectories(carpeta);
        return new Historial(DriverManager.getConnection("jdbc:h2:file:"+carpeta.resolve("cartas").toAbsolutePath()));
    }
    static Historial mysql(int port,String user,String clave) throws Exception {
        if(port<1||port>65535) throw new IllegalArgumentException("Puerto inválido");
        String url="jdbc:mysql://127.0.0.1:"+port+"/toyoloco?connectTimeout=3500&socketTimeout=6000&createDatabaseIfNotExist=true&characterEncoding=UTF-8";
        return new Historial(DriverManager.getConnection(url,user,clave));
    }
    Historial(Connection connection) throws Exception {
        db=connection;
        try(var st=db.createStatement()){
            st.executeUpdate("CREATE TABLE IF NOT EXISTS cartas_toyo (id BIGINT AUTO_INCREMENT PRIMARY KEY, fecha DATE NOT NULL, contenido TEXT NOT NULL)");
        }catch(SQLException e){db.close();throw e;}
    }
    static List<Carta> ejemplos() throws Exception {
        try(var input=Historial.class.getResourceAsStream("/menus.json")){
            return Arrays.asList(new Gson().fromJson(new String(input.readAllBytes(),StandardCharsets.UTF_8),Carta[].class));
        }
    }
    void guardar(Carta c) throws SQLException {
        try(var q=db.prepareStatement("INSERT INTO cartas_toyo(fecha,contenido) VALUES (?,?)")){
            q.setDate(1,java.sql.Date.valueOf(c.date()));q.setString(2,gson.toJson(c));q.executeUpdate();
        }
    }
    // Los guardados más recientes llegan primero. Las plantillas son el último recurso.
    NavigableMap<String,Carta> porFecha() throws Exception {
        NavigableMap<String,Carta> fechas=new TreeMap<>(Comparator.reverseOrder());
        for(Carta c:listar()) fechas.putIfAbsent(c.date(),c);
        return fechas;
    }
    List<Carta> listar() throws Exception {
        List<Carta> list=new ArrayList<>();
        try(var st=db.createStatement();var rs=st.executeQuery("SELECT contenido FROM cartas_toyo ORDER BY id DESC")){
            while(rs.next())list.add(gson.fromJson(rs.getString(1),Carta.class));
        }
        list.addAll(ejemplos());
        return list;
    }
    public void close() throws SQLException {db.close();}
}
