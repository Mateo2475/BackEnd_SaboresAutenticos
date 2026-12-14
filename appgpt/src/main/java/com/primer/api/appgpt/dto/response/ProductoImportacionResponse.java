package com.primer.api.appgpt.dto.response;

import java.util.ArrayList;
import java.util.List;

public class ProductoImportacionResponse {

    private int totalFilas;
    private int insertados;
    private int actualizados;
    private int errores;
    private String mensaje;
    private List<ProductoImportacionFila> filas = new ArrayList<>();

    public int getTotalFilas() {
        return totalFilas;
    }

    public void setTotalFilas(int totalFilas) {
        this.totalFilas = totalFilas;
    }

    public int getInsertados() {
        return insertados;
    }

    public void setInsertados(int insertados) {
        this.insertados = insertados;
    }

    public int getActualizados() {
        return actualizados;
    }

    public void setActualizados(int actualizados) {
        this.actualizados = actualizados;
    }

    public int getErrores() {
        return errores;
    }

    public void setErrores(int errores) {
        this.errores = errores;
    }

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }

    public List<ProductoImportacionFila> getFilas() {
        return filas;
    }

    public void setFilas(List<ProductoImportacionFila> filas) {
        this.filas = filas;
    }
}
