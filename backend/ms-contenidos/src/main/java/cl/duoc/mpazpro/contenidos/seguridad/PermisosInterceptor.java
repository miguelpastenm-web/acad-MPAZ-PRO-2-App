package cl.duoc.mpazpro.contenidos.seguridad;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Revisa cada solicitud a /api/** antes de llegar al controlador: identifica al usuario con
 * las cabeceras X-Usuario-Id y X-Rol y aplica {@link ReglasAcceso}. Las excepciones que lanza
 * las traduce ManejadorErrores a 401 o 403 con el formato {status, mensaje}.
 */
@Component
public class PermisosInterceptor implements HandlerInterceptor {

    /** Atributo de la solicitud donde queda la identidad, para los controladores que la necesitan. */
    public static final String ATRIBUTO_IDENTIDAD = "identidad";

    private final ReglasAcceso reglas;

    public PermisosInterceptor(ReglasAcceso reglas) {
        this.reglas = reglas;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String metodo = request.getMethod();
        String ruta = request.getRequestURI();
        if ("OPTIONS".equalsIgnoreCase(metodo) || reglas.esPublica(metodo, ruta)) {
            return true;
        }
        Identidad identidad = Identidad.desde(
                request.getHeader(Identidad.CABECERA_ID), request.getHeader(Identidad.CABECERA_ROL));
        reglas.verificar(metodo, ruta, request::getParameter, identidad);
        request.setAttribute(ATRIBUTO_IDENTIDAD, identidad);
        return true;
    }
}
