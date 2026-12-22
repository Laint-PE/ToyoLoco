package com.toyoloco;
import javafx.application.*;
import javafx.stage.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.image.*;
import javafx.geometry.*;
import javafx.animation.PauseTransition;
import javafx.util.Duration;
import java.time.LocalDate;
import java.util.*;
import java.io.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.nio.file.Files;

public class Editor extends Application {
    Stage stage;
    Historial db;
    BufferedImage qr;
    final Impresion print=new Impresion();
    final DatePicker fecha=new DatePicker(LocalDate.now());
    final TextField entradas=new TextField(),promo=new TextField(),detalle=new TextField(),oferta=new TextField();
    final CheckBox especial=new CheckBox("Promoción del día"),yape=new CheckBox("Incluir QR de Yape");
    final VBox filas=new VBox(6);
    final Label estado=new Label(), aviso=new Label();
    final ImageView papel=new ImageView();
    final MenuButton abrir=new MenuButton("Abrir carta");
    final Button base=new Button("Base local");
    final PauseTransition espera=new PauseTransition(Duration.millis(170));
    boolean cambios;
    interface Accion {void run() throws Exception;}
    void intentar(Accion a){
        try{a.run();}catch(Exception e){
            Alert alert=new Alert(Alert.AlertType.WARNING,Objects.toString(e.getMessage(),"Revisa los datos ingresados."));alert.initOwner(stage);alert.setHeaderText("No se pudo completar la acción");alert.showAndWait();
        }
    }
    Button boton(String nombre,Accion a){
        Button b=new Button(nombre);b.setOnAction(e->intentar(a));return b;
    }
    boolean aceptar(String texto){
        var d=new Alert(Alert.AlertType.CONFIRMATION,texto,ButtonType.YES,ButtonType.NO);
        d.setHeaderText(null);d.initOwner(stage);return d.showAndWait().orElse(ButtonType.NO)==ButtonType.YES;
    }
    HBox linea(Node... nodes){var h=new HBox(8,nodes);h.setAlignment(Pos.CENTER_LEFT);return h;}
    Region espacio(){Region r=new Region();HBox.setHgrow(r,Priority.ALWAYS);return r;}
    Label titulo(String t){var l=new Label(t);l.getStyleClass().add("titulo");return l;}
    void editar(){cambios=true;estado.setText("Cambios sin guardar");espera.playFromStart();}
    void observar(TextField f){f.textProperty().addListener((o,a,b)->editar());}
    void agregar(Plato p){
        if(filas.getChildren().size()>=12)throw new IllegalArgumentException("En una hoja A4 caben hasta 12 segundos.");
        var n=new TextField(p.name());n.setPromptText("Nombre del plato");HBox.setHgrow(n,Priority.ALWAYS);
        var precio=new TextField(p.price());precio.setPrefWidth(76);observar(n);observar(precio);
        HBox row=linea(n,new Label("S/"),precio);
        Button up=boton("↑",()->{var lista=filas.getChildren();int i=lista.indexOf(row);if(i>0){lista.remove(i);lista.add(i-1,row);editar();}});
        up.setTooltip(new Tooltip("Subir plato"));
        Button del=boton("×",()->{filas.getChildren().remove(row);editar();});del.setTooltip(new Tooltip("Quitar plato"));
        row.getChildren().addAll(up,del);filas.getChildren().add(row);editar();if(p.name().isEmpty())n.requestFocus();
    }
    Carta leer(){
        var items=new ArrayList<Plato>();
        if(fecha.getValue()==null||entradas.getText().isBlank())throw new IllegalArgumentException("Completa la fecha y las entradas.");
        for(Node node:filas.getChildren()){
            var row=((HBox)node).getChildren();
            String name=((TextField)row.get(0)).getText().strip();
            if(name.isBlank())throw new IllegalArgumentException("Escribe el nombre del plato o quita la fila vacía.");
            items.add(new Plato(name,Carta.soles(((TextField)row.get(2)).getText().strip())));
        }
        if(items.isEmpty())throw new IllegalArgumentException("Agrega al menos un segundo.");
        if(especial.isSelected()&&promo.getText().isBlank())throw new IllegalArgumentException("Escribe el nombre de la promoción.");
        return new Carta(fecha.getValue().toString(),entradas.getText().strip(),items,especial.isSelected()?promo.getText().strip():"",detalle.getText(),especial.isSelected()?Carta.soles(oferta.getText().strip()):"20.00",yape.isSelected());
    }
    void cargar(Carta c,boolean hoy){
        fecha.setValue(hoy?LocalDate.now():LocalDate.parse(c.date()));entradas.setText(c.starter());
        filas.getChildren().clear();c.items().forEach(this::agregar);
        especial.setSelected(!c.promo().isEmpty());promo.setText(c.promo());detalle.setText(c.detail());oferta.setText(c.offer());
        yape.setSelected(c.pay() && qr!=null);espera.stop();preview();cambios=false;estado.setText(hoy?"Plantilla para hoy":"Carta recuperada");
    }
    void preview(){
        try{
            var bytes=new ByteArrayOutputStream();
            ImageIO.write(print.render(leer(),qr,2),"png",bytes);
            papel.setImage(new Image(new ByteArrayInputStream(bytes.toByteArray())));aviso.setText("");
        }catch(Exception ex){aviso.setText(ex.getMessage());papel.setImage(null);}
    }
    void guardar() throws Exception{
        Carta c=leer();print.render(c,qr,1);db.guardar(c);cambios=false;estado.setText("Guardada · "+c.fecha());actualizarFechas();
    }
    void actualizarFechas() throws Exception {
        var fechas=db.porFecha();
        abrir.getItems().clear();
        for(Carta c:fechas.values()){
            LocalDate dia=LocalDate.parse(c.date());
            String nombre=dia.equals(LocalDate.now())?"Hoy":dia.equals(LocalDate.now().minusDays(1))?"Ayer":
                dia.getDayOfWeek().getDisplayName(java.time.format.TextStyle.FULL,Locale.forLanguageTag("es"));
            var item=new MenuItem(nombre+"  ·  "+c.fecha()+"  ·  "+c.items().size()+" platos");
            item.setOnAction(e->{
                if(!cambios || aceptar("¿Descartar los cambios sin guardar y abrir la carta del "+c.fecha()+"?"))
                    cargar(c,false);
            });
            abrir.getItems().add(item);
        }
        var versiones=new MenuItem("Ver todas las versiones…");
        versiones.setOnAction(e->intentar(this::historial));
        abrir.getItems().addAll(new SeparatorMenuItem(),versiones);
    }
    void historial() throws Exception{
        var list=new ListView<Carta>();list.getItems().addAll(db.listar());list.setPrefSize(640,380);
        var d=new Dialog<ButtonType>();d.initOwner(stage);d.setTitle("Historial y plantillas");
        var usar=new ButtonType("Usar hoy");var abrir=new ButtonType("Abrir con su fecha");
        d.getDialogPane().setContent(list);d.getDialogPane().getButtonTypes().addAll(usar,abrir,ButtonType.CANCEL);
        var r=d.showAndWait().orElse(ButtonType.CANCEL);var c=list.getSelectionModel().getSelectedItem();
        if(c!=null&&r!=ButtonType.CANCEL&&(!cambios||aceptar("¿Reemplazar los cambios sin guardar?")))cargar(c,r==usar);
    }
    void catalogo() throws Exception{
        var map=new LinkedHashMap<String,Plato>();
        for(var c:db.listar())for(var p:c.items())map.putIfAbsent(p.name(),p);
        var list=new ListView<String>();var filtro=new TextField();filtro.setPromptText("Buscar plato");
        Runnable filtrar=()->list.getItems().setAll(map.keySet().stream().filter(n->n.toLowerCase().contains(filtro.getText().toLowerCase())).toList());
        filtro.textProperty().addListener((o,a,b)->filtrar.run());filtrar.run();
        var d=new Dialog<ButtonType>();d.initOwner(stage);d.setTitle("Agregar del catálogo");
        list.setPrefSize(460,330);d.getDialogPane().setContent(new VBox(8,filtro,list));d.getDialogPane().getButtonTypes().addAll(ButtonType.OK,ButtonType.CANCEL);
        if(d.showAndWait().orElse(ButtonType.CANCEL)==ButtonType.OK&&list.getSelectionModel().getSelectedItem()!=null)agregar(map.get(list.getSelectionModel().getSelectedItem()));
    }
    void conexion() throws Exception{
        var d=new Dialog<ButtonType>();d.initOwner(stage);d.setTitle("Almacenamiento del historial");
        var port=new TextField("3306");var usuario=new TextField("root");var pass=new PasswordField();
        var local=new ButtonType("Usar local");var mysql=new ButtonType("Conectar MySQL");
        d.getDialogPane().setContent(new VBox(8,new Label("XAMPP · 127.0.0.1 · base toyoloco"),new Label("Puerto"),port,new Label("Usuario"),usuario,new Label("Contraseña"),pass,new Label("La conexión se usa durante esta sesión. Cada base conserva su historial.")));
        d.getDialogPane().getButtonTypes().addAll(local,mysql,ButtonType.CANCEL);
        var r=d.showAndWait().orElse(ButtonType.CANCEL);if(r==ButtonType.CANCEL)return;
        var nueva=r==mysql?Historial.mysql(Integer.parseInt(port.getText()),usuario.getText(),pass.getText()):Historial.local();
        db.close();db=nueva;base.setText(r==mysql?"MySQL · toyoloco":"Base local");actualizarFechas();estado.setText("Conexión activa");
    }
    void cambiarQR() throws Exception{
        var f=new FileChooser();f.setTitle("QR de Yape en PNG o JPG");f.getExtensionFilters().add(new FileChooser.ExtensionFilter("Imágenes","*.png","*.jpg","*.jpeg"));
        var file=f.showOpenDialog(stage);if(file==null)return;
        BufferedImage nuevo;
        try{nuevo=Impresion.importar(file);}catch(Exception e){throw new IOException("No se pudo leer el QR. Usa una imagen clara del código.");}
        if(!aceptar("¿Usar este QR en todas las cartas de este equipo? Comprueba el destinatario en Yape antes de imprimir."))return;
        ImageIO.write(nuevo,"png",Historial.carpeta.resolve("yape.png").toFile());qr=nuevo;yape.setDisable(false);yape.setSelected(true);preview();
    }
    void exportar(String tipo) throws Exception{
        var c=leer();var f=new FileChooser();f.setInitialFileName("TOYO-LOCO-"+c.date()+"."+tipo);
        f.getExtensionFilters().add(new FileChooser.ExtensionFilter(tipo.toUpperCase(),"*."+tipo));
        var file=f.showSaveDialog(stage);if(file==null)return;
        if(tipo.equals("pdf")){try(var doc=print.pdf(c,qr)){doc.save(file);}}
        else ImageIO.write(print.render(c,qr,3),"png",file);
        estado.setText("Exportado · "+file.getName());
    }
    @Override public void start(Stage ventana) throws Exception{
        stage=ventana;db=Historial.local();
        var custom=Historial.carpeta.resolve("yape.png");qr=Files.exists(custom)?ImageIO.read(custom.toFile()):Impresion.original();
        espera.setOnFinished(e->preview());
        yape.setDisable(qr==null);
        fecha.setEditable(false);fecha.valueProperty().addListener((o,a,b)->editar());
        for(var t:List.of(entradas,promo,detalle,oferta))observar(t);
        for(var t:List.of(especial,yape))t.selectedProperty().addListener((o,a,b)->editar());
        base.setOnAction(e->intentar(this::conexion));
        var logo=titulo("TOYO LOCO");logo.setId("marca");
        var header=linea(logo,new Label("Cartas del día"),espacio(),base,abrir,boton("Guardar",this::guardar));header.setId("barra");
        var ofertaBox=new VBox(6,linea(promo,new Label("S/"),oferta),detalle);oferta.setPrefWidth(84);HBox.setHgrow(promo,Priority.ALWAYS);
        ofertaBox.visibleProperty().bind(especial.selectedProperty());ofertaBox.managedProperty().bind(especial.selectedProperty());
        promo.setPromptText("Nombre");detalle.setPromptText("Descripción");
        var editor=new VBox(12,linea(titulo("Fecha"),fecha,boton("Usar hoy",()->fecha.setValue(LocalDate.now()))),titulo("Entradas"),entradas,
          linea(titulo("Segundos"),espacio(),boton("Catálogo",this::catalogo),boton("+ Plato",()->agregar(new Plato("","13.00")))),
          filas,new Separator(),especial,ofertaBox,linea(yape,espacio(),boton(qr==null?"Configurar QR":"Cambiar QR",this::cambiarQR)));
        editor.setPadding(new Insets(20));var scroll=new ScrollPane(editor);scroll.setFitToWidth(true);scroll.setMinWidth(490);
        papel.setPreserveRatio(true);aviso.setWrapText(true);aviso.setMaxWidth(320);
        var vista=new StackPane(aviso,papel);vista.setId("vista");vista.setMinSize(250,240);
        papel.fitHeightProperty().bind(vista.heightProperty().subtract(32));papel.fitWidthProperty().bind(vista.widthProperty().subtract(36));
        var centro=new SplitPane(scroll,vista);centro.setDividerPositions(.52);
        var pdf=boton("Exportar PDF",()->exportar("pdf"));pdf.setId("principal");
        var pie=linea(estado,espacio(),boton("Imagen PNG",()->exportar("png")),boton("Imprimir",()->{
            var c=leer();var codigo=qr;new Thread(()->{try{new Impresion().imprimir(c,codigo);}catch(Exception e){Platform.runLater(()->intentar(()->{throw e;}));}}).start();
        }),pdf);pie.setId("pie");
        var scene=new Scene(new BorderPane(centro,header,null,pie,null),1150,800);
        scene.getStylesheets().add(getClass().getResource("/estilo.css").toExternalForm());
        stage.setTitle("Toyo Loco · Gestor de cartas");stage.setScene(scene);stage.setMinWidth(880);stage.setMinHeight(590);
        actualizarFechas();
        var hoy=db.porFecha().get(LocalDate.now().toString());
        if(hoy!=null)cargar(hoy,false);
        else cargar(db.listar().getFirst(),true);
        stage.setOnCloseRequest(e->{if(cambios&&!aceptar("¿Salir sin guardar los cambios en el historial?"))e.consume();});
        stage.setMaximized(true);stage.show();
    }
    @Override public void stop() throws Exception {if(db!=null)db.close();}
}

