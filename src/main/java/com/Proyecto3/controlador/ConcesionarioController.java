package com.Proyecto3.controlador;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

import com.Proyecto3.entities.SolicitudPrueba;
import com.Proyecto3.repositorios.SolicitudPruebaRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.core.env.Environment;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ConcesionarioController {
    private static final List<String> MODELOS = List.of("Alba GT", "Bruma X", "Cima S");
    private static final String NOMBRE = "\\p{L}[\\p{L}\\p{M} .’'-]*";

    private final SolicitudPruebaRepository solicitudes;
    private final boolean demo;

    public ConcesionarioController(SolicitudPruebaRepository solicitudes, Environment entorno) {
        this.solicitudes = solicitudes;
        this.demo = !entorno.matchesProfiles("mysql");
    }

    @GetMapping("/estado")
    public Map<String, Boolean> estado() {
        return Map.of("demo", demo);
    }

    @GetMapping("/modelos")
    public List<String> modelos() {
        return MODELOS;
    }

    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken csrf) {
        return Map.of("headerName", csrf.getHeaderName(), "token", csrf.getToken());
    }

    public record Formulario(
            @NotBlank @Size(max = 60) @Pattern(regexp = NOMBRE) String nombre,
            @NotBlank @Size(max = 60) @Pattern(regexp = NOMBRE) String apellidos,
            @NotBlank @Size(max = 150) @Email @Pattern(regexp = "[^@\\s]+@[^@\\s]+\\.[^@\\s]+") String correo,
            @NotBlank @Size(max = 40) String modelo,
            @NotBlank @Pattern(regexp = "\\d{4}-\\d{2}-\\d{2}") String fecha) {}

    @PostMapping(value = "/pruebas", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> solicitar(@Valid @RequestBody Formulario datos) {
        LocalDate hoy = LocalDate.now();
        LocalDate fecha = LocalDate.parse(datos.fecha());
        if (!MODELOS.contains(datos.modelo()) || !fecha.isAfter(hoy) || fecha.isAfter(hoy.plusDays(90))) {
            throw new SolicitudInvalida();
        }
        solicitudes.save(new SolicitudPrueba(datos.nombre().strip(), datos.apellidos().strip(),
                datos.correo(), datos.modelo(), fecha));
        return Map.of("mensaje", "Solicitud recibida");
    }

    private static class SolicitudInvalida extends RuntimeException {}

    @ExceptionHandler({SolicitudInvalida.class, MethodArgumentNotValidException.class,
            HttpMessageNotReadableException.class, DateTimeParseException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> datosInvalidos() {
        return Map.of("error", "Comprueba los datos, el modelo y la fecha elegida.");
    }

    @ExceptionHandler(DataAccessException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public Map<String, String> sinServicio() {
        return Map.of("error", "No se pudo guardar la solicitud. Inténtalo más tarde.");
    }
}
