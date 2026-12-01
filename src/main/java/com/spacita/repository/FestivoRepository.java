package com.spacita.repository;

import com.spacita.model.Festivo;
import com.spacita.model.Franja;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.DayOfWeek;
import java.time.LocalDate;

public interface FestivoRepository extends JpaRepository<Festivo, LocalDate> {

    /** Franja de tarifa de una fecha: festivo, fin de semana o entre semana (REQ-07). */
    default Franja franjaDe(LocalDate fecha) {
        if (existsById(fecha)) return Franja.FESTIVO;
        DayOfWeek d = fecha.getDayOfWeek();
        return (d == DayOfWeek.SATURDAY || d == DayOfWeek.SUNDAY) ? Franja.FIN_DE_SEMANA : Franja.ENTRE_SEMANA;
    }
}
