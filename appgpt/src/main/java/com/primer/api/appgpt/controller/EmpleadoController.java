package com.primer.api.appgpt.controller;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.primer.api.appgpt.dto.EntityMapper;
import com.primer.api.appgpt.dto.response.EmpleadoResponse;
import com.primer.api.appgpt.entity.Empleado;
import com.primer.api.appgpt.repository.EmpleadoRepository;
import com.primer.api.appgpt.service.EmpleadoService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/empleados")
public class EmpleadoController {

    private final EmpleadoService empleadoService;
    private final EmpleadoRepository empleadoRepository;

    public EmpleadoController(EmpleadoService empleadoService, EmpleadoRepository empleadoRepository) {
        this.empleadoService = empleadoService;
        this.empleadoRepository = empleadoRepository;
    }

    @GetMapping
    public ResponseEntity<Page<EmpleadoResponse>> listar(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        int p = page == null ? 0 : Math.max(page, 0);
        int s = size == null ? 20 : Math.min(Math.max(size, 1), 100);
        Pageable pageable = PageRequest.of(p, s, Sort.by("idEmpleado"));
        Page<Empleado> empleados = empleadoRepository.findAll(pageable);
        return ResponseEntity.ok(empleados.map(EntityMapper::toEmpleadoResponse));
    }

    @GetMapping("/cajeros")
    public ResponseEntity<List<Map<String, Object>>> listarCajeros() {
        List<Map<String, Object>> respuesta = new ArrayList<>();
        for (Object[] fila : empleadoRepository.listarCajeros()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("idEmpleado", fila[0]);
            item.put("nombre", fila[1]);
            respuesta.add(item);
        }
        return ResponseEntity.ok(respuesta);
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> obtenerPorId(@PathVariable Integer id) {
        try {
            return ResponseEntity.ok(EntityMapper.toEmpleadoResponse(empleadoService.obtenerPorId(id)));
        } catch (RuntimeException ex) {
            return ResponseEntity.badRequest().body(java.util.Map.of("error", ex.getMessage()));
        }
    }

    @PostMapping
    public ResponseEntity<?> crear(@Valid @RequestBody Empleado empleado) {
        try {
            return ResponseEntity.ok(EntityMapper.toEmpleadoResponse(empleadoService.guardar(empleado)));
        } catch (RuntimeException ex) {
            return ResponseEntity.badRequest().body(java.util.Map.of("error", ex.getMessage()));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> actualizar(@PathVariable Integer id, @Valid @RequestBody Empleado empleado) {
        try {
            Empleado existente = empleadoService.obtenerPorId(id);
            empleado.setIdEmpleado(id);
            empleado.setUsuario(existente.getUsuario()); // evita desvincular el login del empleado
            return ResponseEntity.ok(EntityMapper.toEmpleadoResponse(empleadoService.guardar(empleado)));
        } catch (RuntimeException ex) {
            return ResponseEntity.badRequest().body(java.util.Map.of("error", ex.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminar(@PathVariable Integer id) {
        try {
            empleadoService.eliminar(id);
            return ResponseEntity.ok(java.util.Map.of("mensaje", "Empleado eliminado."));
        } catch (NoSuchElementException ex) {
            return ResponseEntity.notFound().build();
        } catch (RuntimeException ex) {
            return ResponseEntity.badRequest().body(java.util.Map.of("error", ex.getMessage()));
        }
    }
}
