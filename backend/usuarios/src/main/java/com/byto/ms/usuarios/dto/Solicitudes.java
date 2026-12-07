package com.byto.ms.usuarios.dto;

import com.byto.ms.usuarios.modelo.EstadoUsuario;
import com.byto.ms.usuarios.modelo.Perfil;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Cuerpos JSON que recibe el backend. Son "records": clases de solo datos que Java completa
 * con constructor, getters, equals y toString. Las anotaciones validan el formato antes de
 * llegar al servicio (@Valid en el controlador); si fallan, se responde 400 DATOS_INVALIDOS.
 */
public final class Solicitudes {

    private Solicitudes() {
    }

    /** Exactamente 6 dígitos. */
    public static final String PATRON_PIN = "\\d{6}";

    public record Login(@NotBlank String usuarioId, @NotBlank @Pattern(regexp = PATRON_PIN) String pin) {
        // toString propio: si alguien registra el objeto en un log, el PIN no aparece.
        @Override
        public String toString() {
            return "Login[usuarioId=" + usuarioId + "]";
        }
    }

    public record Registro(
            @NotNull Perfil perfil,
            @NotBlank @Size(min = 3, max = 40) String etiqueta,
            @NotBlank @Pattern(regexp = PATRON_PIN) String pin,
            @NotBlank String pinConfirmacion
    ) {
        @Override
        public String toString() {
            return "Registro[perfil=" + perfil + ", etiqueta=" + etiqueta + "]";
        }
    }

    public record Recuperacion(@NotBlank String usuarioId) {
    }

    public record EditarPerfil(@NotBlank @Size(min = 3, max = 40) String etiqueta) {
    }

    public record CambioPin(
            @NotBlank String pinActual,
            @NotBlank @Pattern(regexp = PATRON_PIN) String pinNuevo,
            @NotBlank String pinConfirmacion
    ) {
        @Override
        public String toString() {
            return "CambioPin[***]";
        }
    }

    /** Lo que el Administrador puede cambiar de una cuenta: aprobarla o desactivarla y sus ubicaciones. */
    public record ActualizarUsuario(
            @NotNull EstadoUsuario estado,
            List<String> ubicacionesIds,
            List<String> ubicacionesConsultaIds
    ) {
    }
}
