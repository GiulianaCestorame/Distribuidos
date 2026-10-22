package com.grupo6.trabajodssd.backend.config;

import com.grupo6.trabajodssd.backend.models.Usuario;
import com.grupo6.trabajodssd.backend.models.enums.Rol;
import com.grupo6.trabajodssd.backend.repositories.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Profile("dev")
public class DemoUserInitializer implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final String demoPassword;

    public DemoUserInitializer(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.demo-users.password}") String demoPassword) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.demoPassword = demoPassword;
    }

    @Override
    public void run(String... args) {
        List<DemoUser> demoUsers = List.of(
                new DemoUser("municipal@mun.com", Rol.OPERADOR_MUNICIPAL),
                new DemoUser("coordinador@coo.com", Rol.CENTRO_COORDINADOR),
                new DemoUser("ong@ong.com", Rol.REPRESENTANTE_ONG),
                new DemoUser("directivo@admin.com", Rol.DIRECTIVO)
        );

        for (DemoUser demoUser : demoUsers) {
            if (usuarioRepository.findByEmailIgnoreCase(demoUser.email()).isEmpty()) {
                Usuario usuario = new Usuario();
                usuario.setEmail(demoUser.email());
                usuario.setContra(passwordEncoder.encode(demoPassword));
                usuario.setRol(demoUser.rol());
                usuarioRepository.save(usuario);
            }
        }
    }

    private record DemoUser(String email, Rol rol) {
    }
}
