package cl.duoc.mpazpro.contenidos.seguridad;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Registra el control de permisos para todas las rutas de la API. */
@Configuration
public class SeguridadConfig implements WebMvcConfigurer {

    private final PermisosInterceptor permisos;

    public SeguridadConfig(PermisosInterceptor permisos) {
        this.permisos = permisos;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(permisos).addPathPatterns("/api/**");
    }
}
