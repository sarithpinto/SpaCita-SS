package com.spacita.config;

import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Fotos del sitio (Pexels, licencia libre). Se usan desde Thymeleaf: ${@fotos.de(s.nombre)}.
 * Si un día no cargan (sin internet), las vistas muestran un fondo verde en su lugar.
 * Para usar fotos propias: ponlas en static/img y cambia aquí las direcciones.
 */
@Component("fotos")
public class Fotos {

    private static final String PEXELS = "https://images.pexels.com/photos/%1$s/pexels-photo-%1$s.jpeg?auto=compress&cs=tinysrgb&w=%2$d";

    public static final String MESA_VELA = "35884499";
    public static final String PIEDRAS = "6560266";
    public static final String FACIAL = "13899862";
    public static final String FACIAL_ESPONJA = "3212164";
    public static final String MASCARILLA = "6560343";
    public static final String ESPALDA = "4085450";
    public static final String ESPALDA_MANOS = "6187653";
    public static final String ESPALDA_CERCA = "6629555";
    public static final String PIES = "6628700";
    public static final String PIES_SPA = "19695966";

    /** Foto grande (portadas y fondos). */
    public String grande(String id) {
        return String.format(PEXELS, id, 1600);
    }

    /** Foto mediana (tarjetas). */
    public String media(String id) {
        return String.format(PEXELS, id, 800);
    }

    /** Foto de un servicio según su nombre (sirve también para servicios nuevos). */
    public String de(String servicio) {
        String n = servicio == null ? "" : servicio.toLowerCase();
        String id;
        if (n.contains("piedra")) id = PIEDRAS;
        else if (n.contains("descontract")) id = ESPALDA_MANOS;
        else if (n.contains("masaje")) id = ESPALDA;
        else if (n.contains("facial") || n.contains("limpieza")) id = FACIAL;
        else if (n.contains("exfolia")) id = ESPALDA_CERCA;
        else if (n.contains("reflexo") || n.contains("pie") || n.contains("pedicure")) id = PIES;
        else if (n.contains("manicure") || n.contains("uña")) id = MASCARILLA;
        else id = MESA_VELA;
        return media(id);
    }

    /** Fotos que van rotando en la portada del sitio. */
    public List<String> portada() {
        return List.of(grande(MESA_VELA), grande(PIEDRAS), grande(FACIAL_ESPONJA), grande(PIES_SPA));
    }

    public String fondoBeneficios() { return grande(ESPALDA_MANOS); }

    public String fondoInvitacion() { return grande(MESA_VELA); }

    /** Fotos del panel lateral del inicio de sesión y del registro. */
    public List<String> acceso() {
        return List.of(grande(PIEDRAS), grande(FACIAL_ESPONJA), grande(ESPALDA));
    }

    /** Foto del saludo en el inicio de cada usuario. */
    public String banner() { return grande(MESA_VELA); }

    /** Fotos de la galería "Conoce el spa". */
    public List<String> galeria() {
        return List.of(media(ESPALDA), media(MASCARILLA), media(PIEDRAS), media(PIES), media(FACIAL), media(MESA_VELA));
    }
}
