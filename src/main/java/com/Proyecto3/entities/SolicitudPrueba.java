package com.Proyecto3.entities;

import java.time.LocalDate;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "solicitud_prueba")
public class SolicitudPrueba {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 60)
    private String nombre;
    @Column(nullable = false, length = 60)
    private String apellidos;
    @Column(nullable = false, length = 150)
    private String correo;
    @Column(nullable = false, length = 40)
    private String modelo;
    @Column(nullable = false)
    private LocalDate fecha;

    protected SolicitudPrueba() {}

    public SolicitudPrueba(String nombre, String apellidos, String correo, String modelo, LocalDate fecha) {
        this.nombre = nombre;
        this.apellidos = apellidos;
        this.correo = correo;
        this.modelo = modelo;
        this.fecha = fecha;
    }
}
