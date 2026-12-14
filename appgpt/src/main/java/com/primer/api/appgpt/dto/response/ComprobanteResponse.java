package com.primer.api.appgpt.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ComprobanteResponse {

    private Integer idComprobante;
    private Integer idVenta;
    private String tipo;
    private String serie;
    private Integer numero;
    private BigDecimal total;
    private LocalDateTime fechaEmision;

    public ComprobanteResponse() {
    }

    public ComprobanteResponse(Integer idComprobante, Integer idVenta, String tipo, String serie,
                               Integer numero, BigDecimal total, LocalDateTime fechaEmision) {
        this.idComprobante = idComprobante;
        this.idVenta = idVenta;
        this.tipo = tipo;
        this.serie = serie;
        this.numero = numero;
        this.total = total;
        this.fechaEmision = fechaEmision;
    }

    public Integer getIdComprobante() {
        return idComprobante;
    }

    public void setIdComprobante(Integer idComprobante) {
        this.idComprobante = idComprobante;
    }

    public Integer getIdVenta() {
        return idVenta;
    }

    public void setIdVenta(Integer idVenta) {
        this.idVenta = idVenta;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public String getSerie() {
        return serie;
    }

    public void setSerie(String serie) {
        this.serie = serie;
    }

    public Integer getNumero() {
        return numero;
    }

    public void setNumero(Integer numero) {
        this.numero = numero;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public LocalDateTime getFechaEmision() {
        return fechaEmision;
    }

    public void setFechaEmision(LocalDateTime fechaEmision) {
        this.fechaEmision = fechaEmision;
    }
}
