
package com.grupo6.trabajodssd.backend.config;

import com.grupo6.trabajodssd.backend.models.Usuario;
import com.grupo6.trabajodssd.backend.models.enums.Rol;
import com.grupo6.trabajodssd.backend.repositories.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(1)
@RequiredArgsConstructor
public class UsuarioInitializer implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;

    @Override
    public void run(String... args) {
        crearSiNoExiste("lucas.op", "Lucas Operador",
                "lucas.op@mun.com", "1234", Rol.OPERADOR_MUNICIPAL);

        crearSiNoExiste("john.coord", "John Coordinador",
                "john.coord@coo.com", "1234", Rol.CENTRO_COORDINADOR);

        crearSiNoExiste("carlos.ong", "Carlos Cruz Roja",
                "carlos.ong@ong.com", "1234", Rol.REPRESENTANTE_ONG);

        crearSiNoExiste("maria.ong", "María Cascos Blancos",
                "maria.ong@ong.com", "1234", Rol.REPRESENTANTE_ONG);

        crearOActualizarDirectivo();
    }

    private void crearSiNoExiste(
            String usuario,
            String nombre,
            String email,
            String contra,
            Rol rol
    ) {
        if (usuarioRepository.existsByUsuarioIgnoreCase(usuario)
                || usuarioRepository.existsByEmailIgnoreCase(email)) {
            return;
        }

        Usuario u = new Usuario();
        u.setUsuario(usuario);
        u.setNombre(nombre);
        u.setEmail(email);
        u.setContra(contra);
        u.setRol(rol);

        usuarioRepository.save(u);
    }

    private void crearOActualizarDirectivo() {
        Usuario directivo = usuarioRepository
                .findByEmailIgnoreCaseOrUsuarioIgnoreCase(
                        "directivo@mun.com", "juana.direc"
                )
                .orElseGet(Usuario::new);

        directivo.setUsuario("juana.direc");
        directivo.setNombre("Directivo General");
        directivo.setEmail("directivo@mun.com");
        directivo.setContra("1234");
        directivo.setRol(Rol.DIRECTIVO);

        usuarioRepository.save(directivo);
    }
}