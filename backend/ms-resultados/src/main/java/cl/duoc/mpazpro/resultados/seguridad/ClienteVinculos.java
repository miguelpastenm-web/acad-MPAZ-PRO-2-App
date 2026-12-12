package cl.duoc.mpazpro.resultados.seguridad;

import java.util.Set;

/** Consulta a ms-usuarios qué estudiantes tiene vinculados (y aprobados) un apoderado. */
public interface ClienteVinculos {

    Set<Integer> estudiantesVinculados(Identidad apoderado);
}
