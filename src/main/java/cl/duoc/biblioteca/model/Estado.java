package cl.duoc.biblioteca.model;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Estados posibles de un libro y las transiciones permitidas entre ellos (C6).
 * <pre>
 * Disponible  -> Prestado, En revisión, Retirado
 * Prestado    -> Disponible, En revisión
 * En revisión -> Disponible, Retirado
 * Retirado    -> (estado final, sin transiciones)
 * </pre>
 */
public final class Estado {

    public static final String DISPONIBLE = "Disponible";
    public static final String PRESTADO = "Prestado";
    public static final String EN_REVISION = "En revisión";
    public static final String RETIRADO = "Retirado";

    public static final List<String> TODOS = List.of(DISPONIBLE, PRESTADO, EN_REVISION, RETIRADO);

    private static final Map<String, Set<String>> TRANSICIONES = Map.of(
            DISPONIBLE, Set.of(PRESTADO, EN_REVISION, RETIRADO),
            PRESTADO, Set.of(DISPONIBLE, EN_REVISION),
            EN_REVISION, Set.of(DISPONIBLE, RETIRADO),
            RETIRADO, Set.of());

    private Estado() {
    }

    public static boolean esValido(String estado) {
        return TODOS.contains(estado);
    }

    public static boolean transicionPermitida(String desde, String hacia) {
        return TRANSICIONES.getOrDefault(desde, Set.of()).contains(hacia);
    }

    /**
     * Estados a los que se puede pasar desde el estado indicado, en el orden de {@link #TODOS}.
     */
    public static List<String> destinosDesde(String desde) {
        return TODOS.stream().filter(destino -> transicionPermitida(desde, destino)).toList();
    }
}
