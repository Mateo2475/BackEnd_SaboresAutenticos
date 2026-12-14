package com.primer.api.appgpt.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.primer.api.appgpt.dto.request.RegisterRequest;
import com.primer.api.appgpt.entity.Authority;
import com.primer.api.appgpt.entity.Empleado;
import com.primer.api.appgpt.entity.Usuario;
import com.primer.api.appgpt.repository.AuthorityRepository;
import com.primer.api.appgpt.repository.EmpleadoRepository;
import com.primer.api.appgpt.repository.UsuarioRepository;

@Service
public class RegistroUsuarioService {

    private static final String PREFIJO_ROL = "ROLE_";

    private final UsuarioRepository usuarioRepository;
    private final AuthorityRepository authorityRepository;
    private final EmpleadoRepository empleadoRepository;

    public RegistroUsuarioService(UsuarioRepository usuarioRepository,
                                  AuthorityRepository authorityRepository,
                                  EmpleadoRepository empleadoRepository) {
        this.usuarioRepository = usuarioRepository;
        this.authorityRepository = authorityRepository;
        this.empleadoRepository = empleadoRepository;
    }

    @Transactional
    public void guardar(RegisterRequest request, String passwordHash, String rol) {
        Usuario usuario = new Usuario();
        usuario.setUsername(request.getUsername());
        usuario.setPassword(passwordHash);
        usuario.setEnabled(true);
        usuario.setIntentosFallidos(0);
        usuario.setBloqueadoHasta(null);
        usuarioRepository.save(usuario);

        Authority authority = new Authority();
        authority.setUsername(usuario.getUsername());
        authority.setAuthority(PREFIJO_ROL + rol);
        authorityRepository.save(authority);

        if (request.getNombres() != null && request.getDni() != null) {
            Empleado empleado = new Empleado();
            empleado.setUsuario(usuario);
            empleado.setNombres(request.getNombres());
            empleado.setApellidos(request.getApellidos());
            empleado.setDni(request.getDni());
            empleado.setCorreo(request.getCorreo());
            empleado.setTelefono(request.getTelefono());
            empleadoRepository.save(empleado);
        }
    }
}
