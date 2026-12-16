package cl.duoc.prestaaula.equipos.service;

import java.util.Collection;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Códigos internos por tipo: Notebook -> NTB-001, NTB-002... (misma regla que la app). */
public final class CodigosEquipo {

    private static final Map<String, String> PREFIJOS = Map.of(
            "Notebook", "NTB",
            "Tablet", "TAB",
            "Proyector", "PRY",
            "Impresora", "IMP",
            "Cable HDMI", "HDMI",
            "Parlante", "PAR",
            "Cámara", "CAM",
            "Otro", "OTR"
    );

    private CodigosEquipo() {
    }

    public static String prefijo(String tipo) {
        return PREFIJOS.getOrDefault(tipo, "OTR");
    }

    /** Sigue al mayor número registrado del tipo: con NTB-001 y NTB-004 -> NTB-005. */
    public static String siguiente(String tipo, Collection<String> registrados) {
        String prefijo = prefijo(tipo);
        Pattern patron = Pattern.compile("^" + Pattern.quote(prefijo) + "-(\\d+)$");
        int mayor = 0;
        for (String codigo : registrados) {
            Matcher m = patron.matcher(codigo.trim().toUpperCase());
            if (m.matches()) mayor = Math.max(mayor, Integer.parseInt(m.group(1)));
        }
        return String.format("%s-%03d", prefijo, mayor + 1);
    }
}
