package cl.duoc.mpazpro.usuarios.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class BeansConfig {

    /** BCrypt guarda la contraseña como hash con sal; nunca se guarda en texto plano. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Reloj inyectable para poder probar el vencimiento de los códigos. */
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
