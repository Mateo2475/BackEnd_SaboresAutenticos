package com.primer.api.appgpt.service;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TimeZone;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.primer.api.appgpt.dto.response.ProductoImportacionFila;
import com.primer.api.appgpt.dto.response.ProductoImportacionResponse;
import com.primer.api.appgpt.entity.Categoria;
import com.primer.api.appgpt.entity.Producto;
import com.primer.api.appgpt.repository.CategoriaRepository;
import com.primer.api.appgpt.repository.ProductoRepository;

@Service
public class ProductoImportacionService {

    private static final List<String> CABECERAS = List.of(
            "IdProducto", "IdCategoria", "Nombre", "Precio", "Stock", "StockMinimo", "FechaCaducidad", "Activo");

    private static final Map<String, String> ALIASES = Map.ofEntries(
            Map.entry("idproducto", "IdProducto"),
            Map.entry("id", "IdProducto"),
            Map.entry("idcategoria", "IdCategoria"),
            Map.entry("categoria", "IdCategoria"),
            Map.entry("nombre", "Nombre"),
            Map.entry("producto", "Nombre"),
            Map.entry("precio", "Precio"),
            Map.entry("stock", "Stock"),
            Map.entry("stockminimo", "StockMinimo"),
            Map.entry("stockmin", "StockMinimo"),
            Map.entry("minimo", "StockMinimo"),
            Map.entry("fechacaducidad", "FechaCaducidad"),
            Map.entry("caducidad", "FechaCaducidad"),
            Map.entry("fechacad", "FechaCaducidad"),
            Map.entry("activo", "Activo"),
            Map.entry("estado", "Activo"));

    private static final DateTimeFormatter LATINO = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);

    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;

    public ProductoImportacionService(ProductoRepository productoRepository,
                                      CategoriaRepository categoriaRepository) {
        this.productoRepository = productoRepository;
        this.categoriaRepository = categoriaRepository;
    }

    public ProductoImportacionResponse validar(MultipartFile archivo) {
        List<List<String>> filas = leerArchivo(archivo);
        if (filas.isEmpty()) {
            throw new RuntimeException("El archivo está vacío.");
        }

        Map<String, Integer> indices = mapearCabeceras(filas.get(0));
        ProductoImportacionResponse respuesta = new ProductoImportacionResponse();
        Set<Integer> idsVistos = new HashSet<>();
        Set<String> clavesVistas = new HashSet<>();

        for (int i = 1; i < filas.size(); i++) {
            List<String> valores = filas.get(i);
            if (estaVacia(valores)) {
                continue;
            }

            ProductoImportacionFila fila = new ProductoImportacionFila();
            fila.setFila(i + 1);
            List<String> errores = fila.getErrores();

            Integer idProducto = entero(valor(indices, "IdProducto", valores), "IdProducto", false, errores);
            if (idProducto != null && idProducto <= 0) {
                errores.add("IdProducto debe ser un número positivo.");
            }
            Integer idCategoria = entero(valor(indices, "IdCategoria", valores), "IdCategoria", true, errores);
            if (idCategoria != null && idCategoria <= 0) {
                errores.add("IdCategoria debe ser un número positivo.");
            }

            String nombre = valor(indices, "Nombre", valores).trim();
            if (nombre.isEmpty()) {
                errores.add("Nombre es obligatorio.");
            } else if (nombre.length() > 100) {
                errores.add("Nombre no puede superar los 100 caracteres.");
            }

            BigDecimal precio = decimal(valor(indices, "Precio", valores), "Precio", errores);
            if (precio != null && precio.compareTo(BigDecimal.ZERO) <= 0) {
                errores.add("Precio debe ser mayor a 0.");
            }
            Integer stock = entero(valor(indices, "Stock", valores), "Stock", true, errores);
            if (stock != null && stock < 0) {
                errores.add("Stock no puede ser negativo.");
            }
            Integer stockMinimo = entero(valor(indices, "StockMinimo", valores), "StockMinimo", true, errores);
            if (stockMinimo != null && stockMinimo < 0) {
                errores.add("StockMinimo no puede ser negativo.");
            }
            String fechaCaducidad = fecha(valor(indices, "FechaCaducidad", valores), errores);
            boolean activo = booleano(valor(indices, "Activo", valores), errores);

            fila.setIdProducto(idProducto);
            fila.setIdCategoria(idCategoria);
            fila.setNombre(nombre);
            fila.setPrecio(precio);
            fila.setStock(stock);
            fila.setStockMinimo(stockMinimo);
            fila.setFechaCaducidad(fechaCaducidad);
            fila.setActivo(activo);

            Producto existentePorId = idProducto != null
                    ? productoRepository.findById(idProducto).orElse(null)
                    : null;
            if (idProducto != null && existentePorId == null) {
                errores.add("No existe un producto con IdProducto " + idProducto
                        + ". Deje el campo vacío para registrarlo como nuevo.");
            }
            if (idProducto != null && !idsVistos.add(idProducto)) {
                errores.add("IdProducto " + idProducto + " está repetido en el archivo.");
            }
            if (idCategoria != null && categoriaRepository.findById(idCategoria).isEmpty()) {
                errores.add("No existe una categoría con IdCategoria " + idCategoria + ".");
            }

            Producto existentePorNombre = null;
            if (idCategoria != null && !nombre.isBlank()) {
                String clave = nombre.toLowerCase(Locale.ROOT) + "|" + idCategoria;
                if (!clavesVistas.add(clave)) {
                    errores.add("El producto " + nombre + " está repetido en el archivo para la misma categoría.");
                }
                existentePorNombre = productoRepository
                        .findByNombreIgnoreCaseAndCategoria_IdCategoria(nombre, idCategoria)
                        .orElse(null);
                if (existentePorNombre != null && (existentePorId == null
                        || !Objects.equals(existentePorNombre.getIdProducto(), existentePorId.getIdProducto()))) {
                    errores.add("Ya existe un producto llamado " + nombre + " en esa categoría (IdProducto "
                            + existentePorNombre.getIdProducto() + ").");
                }
            }

            if (!errores.isEmpty()) {
                fila.setAccion("ERROR");
            } else if (existentePorId != null) {
                fila.setAccion("ACTUALIZAR");
                fila.setIdProductoDestino(existentePorId.getIdProducto());
            } else if (existentePorNombre != null) {
                fila.setAccion("ACTUALIZAR");
                fila.setIdProductoDestino(existentePorNombre.getIdProducto());
            } else {
                fila.setAccion("INSERTAR");
            }

            respuesta.getFilas().add(fila);
        }

        respuesta.setTotalFilas(respuesta.getFilas().size());
        respuesta.setErrores((int) respuesta.getFilas().stream().filter(f -> "ERROR".equals(f.getAccion())).count());
        if (respuesta.getErrores() > 0) {
            respuesta.setMensaje("Se detectaron " + respuesta.getErrores()
                    + " filas con errores. Corrija el archivo antes de importar.");
        } else {
            long nuevos = respuesta.getFilas().stream().filter(f -> "INSERTAR".equals(f.getAccion())).count();
            long actualizados = respuesta.getFilas().stream().filter(f -> "ACTUALIZAR".equals(f.getAccion())).count();
            respuesta.setMensaje("Vista previa lista: " + nuevos + " productos nuevos y "
                    + actualizados + " actualizaciones.");
        }
        return respuesta;
    }

    @Transactional
    public ProductoImportacionResponse importar(MultipartFile archivo) {
        ProductoImportacionResponse respuesta = validar(archivo);
        if (respuesta.getErrores() > 0) {
            respuesta.setMensaje("No se importó ningún producto porque el archivo contiene errores.");
            return respuesta;
        }

        for (ProductoImportacionFila fila : respuesta.getFilas()) {
            Categoria categoria = categoriaRepository.findById(fila.getIdCategoria())
                    .orElseThrow(() -> new RuntimeException("Categoría no encontrada en la fila " + fila.getFila()));
            Producto producto;
            if ("ACTUALIZAR".equals(fila.getAccion())) {
                producto = productoRepository.findById(fila.getIdProductoDestino())
                        .orElseThrow(() -> new RuntimeException("Producto no encontrado en la fila " + fila.getFila()));
            } else {
                producto = new Producto();
            }

            producto.setCategoria(categoria);
            producto.setNombre(fila.getNombre().trim());
            producto.setPrecio(fila.getPrecio());
            producto.setStock(fila.getStock());
            producto.setStockMinimo(fila.getStockMinimo());
            producto.setActivo(fila.isActivo());
            producto.setFechaCaducidad(fila.getFechaCaducidad() == null || fila.getFechaCaducidad().isBlank()
                    ? null
                    : LocalDate.parse(fila.getFechaCaducidad()));
            productoRepository.save(producto);

            if ("INSERTAR".equals(fila.getAccion())) {
                respuesta.setInsertados(respuesta.getInsertados() + 1);
            } else {
                respuesta.setActualizados(respuesta.getActualizados() + 1);
            }
        }

        respuesta.setMensaje("Importación completada: " + respuesta.getInsertados()
                + " productos nuevos y " + respuesta.getActualizados() + " actualizados.");
        return respuesta;
    }

    private List<List<String>> leerArchivo(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new RuntimeException("Seleccione un archivo Excel o CSV.");
        }
        String nombre = archivo.getOriginalFilename() == null ? "" : archivo.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (nombre.endsWith(".csv")) {
            return leerCsv(archivo);
        }
        if (nombre.endsWith(".xlsx") || nombre.endsWith(".xls")) {
            return leerExcel(archivo);
        }
        throw new RuntimeException("Formato no soportado. Use un archivo .xlsx, .xls o .csv.");
    }

    private List<List<String>> leerExcel(MultipartFile archivo) {
        try (Workbook libro = WorkbookFactory.create(archivo.getInputStream())) {
            Sheet hoja = libro.getSheetAt(0);
            DataFormatter formateador = new DataFormatter(Locale.ROOT);
            List<List<String>> filas = new ArrayList<>();
            for (int i = 0; i <= hoja.getLastRowNum(); i++) {
                Row fila = hoja.getRow(i);
                List<String> valores = new ArrayList<>();
                if (fila == null) {
                    filas.add(valores);
                    continue;
                }
                int celdas = Math.max(fila.getLastCellNum(), CABECERAS.size());
                for (int c = 0; c < celdas; c++) {
                    Cell celda = fila.getCell(c, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
                    valores.add(valorCelda(celda, formateador));
                }
                filas.add(valores);
            }
            return filas;
        } catch (Exception ex) {
            throw new RuntimeException("No se pudo leer el archivo de Excel: " + ex.getMessage());
        }
    }

    private String valorCelda(Cell celda, DataFormatter formateador) {
        if (celda == null) {
            return "";
        }
        if (DateUtil.isCellDateFormatted(celda)) {
            Date fecha = DateUtil.getJavaDate(celda.getNumericCellValue(),
                    TimeZone.getTimeZone("America/Lima"));
            return fecha.toInstant().atZone(ZoneId.of("America/Lima")).toLocalDate()
                    .format(DateTimeFormatter.ISO_LOCAL_DATE);
        }
        return formateador.formatCellValue(celda).trim();
    }

    private List<List<String>> leerCsv(MultipartFile archivo) {
        String contenido;
        try {
            contenido = new String(archivo.getBytes(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new RuntimeException("No se pudo leer el archivo CSV.");
        }
        if (!contenido.isEmpty() && contenido.charAt(0) == '\uFEFF') {
            contenido = contenido.substring(1);
        }
        return parsearCsv(contenido, detectarSeparador(contenido));
    }

    private char detectarSeparador(String contenido) {
        int fin = contenido.indexOf('\n');
        String primeraLinea = fin >= 0 ? contenido.substring(0, fin) : contenido;
        long comas = primeraLinea.chars().filter(c -> c == ',').count();
        long puntoComas = primeraLinea.chars().filter(c -> c == ';').count();
        return puntoComas > comas ? ';' : ',';
    }

    private List<List<String>> parsearCsv(String contenido, char separador) {
        List<List<String>> filas = new ArrayList<>();
        List<String> fila = new ArrayList<>();
        StringBuilder actual = new StringBuilder();
        boolean entreComillas = false;
        char[] caracteres = contenido.toCharArray();

        for (int i = 0; i < caracteres.length; i++) {
            char c = caracteres[i];
            if (entreComillas) {
                if (c == '"') {
                    if (i + 1 < caracteres.length && caracteres[i + 1] == '"') {
                        actual.append('"');
                        i++;
                    } else {
                        entreComillas = false;
                    }
                } else {
                    actual.append(c);
                }
            } else if (c == '"') {
                entreComillas = true;
            } else if (c == separador) {
                fila.add(actual.toString().trim());
                actual.setLength(0);
            } else if (c == '\n' || c == '\r') {
                if (c == '\r' && i + 1 < caracteres.length && caracteres[i + 1] == '\n') {
                    i++;
                }
                fila.add(actual.toString().trim());
                filas.add(new ArrayList<>(fila));
                fila.clear();
                actual.setLength(0);
            } else {
                actual.append(c);
            }
        }
        if (actual.length() > 0 || !fila.isEmpty()) {
            fila.add(actual.toString().trim());
            filas.add(fila);
        }
        return filas;
    }

    private Map<String, Integer> mapearCabeceras(List<String> cabecera) {
        Map<String, Integer> indices = new HashMap<>();
        for (int i = 0; i < cabecera.size(); i++) {
            String campo = ALIASES.get(normalizar(cabecera.get(i)));
            if (campo != null) {
                indices.put(campo, i);
            }
        }
        List<String> faltantes = CABECERAS.stream().filter(c -> !indices.containsKey(c)).toList();
        if (!faltantes.isEmpty()) {
            throw new RuntimeException("El archivo no respeta la estructura de Producto. Faltan columnas: "
                    + String.join(", ", faltantes));
        }
        return indices;
    }

    private String normalizar(String texto) {
        return texto.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

    private String valor(Map<String, Integer> indices, String campo, List<String> valores) {
        Integer indice = indices.get(campo);
        if (indice == null || indice >= valores.size()) {
            return "";
        }
        return valores.get(indice) == null ? "" : valores.get(indice).trim();
    }

    private boolean estaVacia(List<String> valores) {
        return valores.stream().allMatch(v -> v == null || v.isBlank());
    }

    private Integer entero(String texto, String campo, boolean obligatorio, List<String> errores) {
        if (texto.isBlank()) {
            if (obligatorio) {
                errores.add(campo + " es obligatorio.");
            }
            return null;
        }
        try {
            return new BigDecimal(normalizarNumero(texto)).intValueExact();
        } catch (RuntimeException ex) {
            errores.add(campo + " debe ser un número entero.");
            return null;
        }
    }

    private BigDecimal decimal(String texto, String campo, List<String> errores) {
        if (texto.isBlank()) {
            errores.add(campo + " es obligatorio.");
            return null;
        }
        try {
            return new BigDecimal(normalizarNumero(texto));
        } catch (RuntimeException ex) {
            errores.add(campo + " debe ser un valor numérico.");
            return null;
        }
    }

    private String normalizarNumero(String texto) {
        String valor = texto.trim().replace("S/", "").replace("s/", "").replace(" ", "");
        if (valor.contains(",") && valor.contains(".")) {
            if (valor.lastIndexOf(',') > valor.lastIndexOf('.')) {
                valor = valor.replace(".", "").replace(',', '.');
            } else {
                valor = valor.replace(",", "");
            }
        } else if (valor.contains(",")) {
            valor = valor.replace(',', '.');
        }
        return valor;
    }

    private String fecha(String texto, List<String> errores) {
        if (texto.isBlank()) {
            return null;
        }
        String valor = texto.trim();
        try {
            return LocalDate.parse(valor, DateTimeFormatter.ISO_LOCAL_DATE).format(DateTimeFormatter.ISO_LOCAL_DATE);
        } catch (RuntimeException ignorado) {
            try {
                return LocalDate.parse(valor, LATINO).format(DateTimeFormatter.ISO_LOCAL_DATE);
            } catch (RuntimeException ignoradoTambien) {
                try {
                    Date fecha = DateUtil.getJavaDate(new BigDecimal(normalizarNumero(valor)).doubleValue(),
                            TimeZone.getTimeZone("America/Lima"));
                    return fecha.toInstant().atZone(ZoneId.of("America/Lima")).toLocalDate()
                            .format(DateTimeFormatter.ISO_LOCAL_DATE);
                } catch (RuntimeException ex) {
                    errores.add("FechaCaducidad debe tener formato yyyy-MM-dd o dd/MM/yyyy.");
                    return null;
                }
            }
        }
    }

    private boolean booleano(String texto, List<String> errores) {
        if (texto.isBlank()) {
            return true;
        }
        String valor = texto.trim().toLowerCase(Locale.ROOT);
        if (List.of("1", "true", "si", "sí", "s", "yes", "y", "activo").contains(valor)) {
            return true;
        }
        if (List.of("0", "false", "no", "n", "inactivo").contains(valor)) {
            return false;
        }
        errores.add("Activo debe ser TRUE/FALSE, 1/0, SÍ/NO o ACTIVO/INACTIVO.");
        return true;
    }
}
