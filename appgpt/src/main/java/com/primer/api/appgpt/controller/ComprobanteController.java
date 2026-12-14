package com.primer.api.appgpt.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import java.util.Map;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.primer.api.appgpt.dto.EntityMapper;
import com.primer.api.appgpt.entity.Comprobante;
import com.primer.api.appgpt.dto.response.ComprobanteResponse;
import com.primer.api.appgpt.repository.ComprobanteRepository;
import com.primer.api.appgpt.service.ComprobanteService;

@RestController
@RequestMapping("/api/comprobantes")
public class ComprobanteController {

    private final ComprobanteService comprobanteService;
    private final ComprobanteRepository comprobanteRepository;

    public ComprobanteController(ComprobanteService comprobanteService, ComprobanteRepository comprobanteRepository) {
        this.comprobanteService = comprobanteService;
        this.comprobanteRepository = comprobanteRepository;
    }

    /**
     * Historial paginado de comprobantes, con filtro opcional por rango de fechas.
     * Ejemplo: /api/comprobantes?desde=2026-01-01&hasta=2026-01-31&page=0&size=20
     */
    @GetMapping
    public ResponseEntity<Page<ComprobanteResponse>> listar(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {

        int p = page == null ? 0 : Math.max(page, 0);
        int s = size == null ? 20 : Math.min(Math.max(size, 1), 100);
        Pageable pageable = PageRequest.of(p, s);
        LocalDateTime inicio = desde != null ? desde.atStartOfDay() : null;
        LocalDateTime fin = hasta != null ? hasta.atTime(LocalTime.MAX) : null;
        return ResponseEntity.ok(comprobanteRepository.listarConFiltros(inicio, fin, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> obtenerPorId(@PathVariable Integer id) {
        try {
            return ResponseEntity.ok(EntityMapper.toComprobanteResponse(comprobanteService.obtenerPorId(id)));
        } catch (RuntimeException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    @GetMapping("/venta/{idVenta}")
    public ResponseEntity<List<ComprobanteResponse>> porVenta(@PathVariable Integer idVenta) {
        List<ComprobanteResponse> respuesta = comprobanteService.listarPorVenta(idVenta).stream()
                .map(EntityMapper::toComprobanteResponse)
                .toList();
        return ResponseEntity.ok(respuesta);
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> pdf(@PathVariable Integer id) {
        byte[] contenido = comprobanteService.generarPdfComprobante(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"comprobante_" + id + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(contenido);
    }

    @GetMapping("/{id}/reimprimir")
    public ResponseEntity<byte[]> reimprimir(@PathVariable Integer id) {
        return pdf(id);
    }

    @GetMapping("/{id}/xml")
    public ResponseEntity<String> xml(@PathVariable Integer id) {
        return ResponseEntity.ok(comprobanteService.generarXmlComprobante(id));
    }
}
