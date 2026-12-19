package com.Proyecto3.repositorios;

import com.Proyecto3.entities.SolicitudPrueba;
import org.springframework.data.repository.Repository;

public interface SolicitudPruebaRepository extends Repository<SolicitudPrueba, Long> {
    SolicitudPrueba save(SolicitudPrueba solicitud);
}
