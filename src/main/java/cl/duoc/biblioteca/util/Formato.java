package cl.duoc.biblioteca.util;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Utilidades de formato para mostrar datos al usuario.
 */
public final class Formato {

    private static final DecimalFormatSymbols SIMBOLOS_CHILE =
            DecimalFormatSymbols.getInstance(Locale.forLanguageTag("es-CL"));

    private Formato() {
    }

    /**
     * Da formato de pesos chilenos a un monto. Ejemplo: 42000 se muestra como $42.000.
     */
    public static String pesos(double monto) {
        return new DecimalFormat("$#,##0", SIMBOLOS_CHILE).format(monto);
    }
}
