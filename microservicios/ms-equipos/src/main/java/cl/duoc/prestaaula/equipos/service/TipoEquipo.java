package cl.duoc.prestaaula.equipos.service;

import java.text.Normalizer;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Deduce el tipo de equipo del CRA a partir de un nombre libre:
 * "Notebook de aula" -> "Notebook", "Proyector" -> "Proyector", "Pizarra" -> "Otro".
 * La API del profesor no informa el tipo, por eso se deduce de las palabras del nombre.
 */
public final class TipoEquipo {

    private static final Map<String, List<String>> PALABRAS = new LinkedHashMap<>();

    static {
        PALABRAS.put("Notebook", List.of("notebook", "laptop", "portatil", "computador"));
        PALABRAS.put("Tablet", List.of("tablet", "ipad"));
        PALABRAS.put("Proyector", List.of("proyector", "datashow", "data show"));
        PALABRAS.put("Impresora", List.of("impresora", "printer", "multifuncional"));
        PALABRAS.put("Cable HDMI", List.of("hdmi", "cable", "adaptador"));
        PALABRAS.put("Parlante", List.of("parlante", "altavoz", "speaker"));
        PALABRAS.put("Cámara", List.of("camara", "webcam"));
    }

    private TipoEquipo() {
    }

    /** "Cámara Web" -> "camara web": minúsculas y sin tildes. */
    static String normalizar(String texto) {
        return Normalizer.normalize(texto.toLowerCase(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }

    public static String inferir(String nombre) {
        String texto = normalizar(nombre == null ? "" : nombre);
        for (Map.Entry<String, List<String>> entrada : PALABRAS.entrySet()) {
            for (String palabra : entrada.getValue()) {
                if (texto.contains(palabra)) return entrada.getKey();
            }
        }
        return "Otro";
    }
}
