package com.byto.ms.inventario.seguridad;

import com.byto.ms.inventario.excepcion.NoAutenticadoException;
import com.byto.ms.inventario.excepcion.ServicioNoDisponibleException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

/**
 * Comunicación entre microservicios: le pregunta al de usuarios quién es el dueño de un token.
 *
 * Así cada microservicio tiene su propia responsabilidad y su propia base de datos:
 * "inventario" no guarda usuarios ni PIN, solo confía en lo que responde "usuarios".
 */
@Component
public class ClienteUsuarios {

    private final RestClient cliente;

    /** La dirección se configura en application.properties (byto.usuarios.url). */
    public ClienteUsuarios(RestClient.Builder constructor, @Value("${byto.usuarios.url}") String urlUsuarios) {
        this.cliente = constructor.baseUrl(urlUsuarios).build();
    }

    /**
     * @param cabeceraAutorizacion "Bearer <token>", tal como llegó desde la app.
     * @throws NoAutenticadoException si usuarios rechaza el token (401).
     * @throws ServicioNoDisponibleException si usuarios no responde (503).
     */
    public UsuarioSesion usuarioDe(String cabeceraAutorizacion) {
        if (cabeceraAutorizacion == null || cabeceraAutorizacion.isBlank()) {
            throw new NoAutenticadoException("SIN_SESION", "Falta el token de sesión.");
        }
        try {
            UsuarioSesion usuario = cliente.get()
                    .uri("/api/v1/sesion")
                    .header(HttpHeaders.AUTHORIZATION, cabeceraAutorizacion)
                    .retrieve()
                    .body(UsuarioSesion.class);
            if (usuario == null) {
                throw new NoAutenticadoException("SESION_INVALIDA", "La sesión no es válida.");
            }
            return usuario;
        } catch (HttpClientErrorException e) {
            // 401 u otro 4xx: el token no sirve (vencido, cerrado o inventado).
            throw new NoAutenticadoException("SESION_INVALIDA", "La sesión no es válida; vuelve a ingresar.");
        } catch (ResourceAccessException e) {
            // No hubo respuesta: el microservicio de usuarios está apagado o no se alcanza.
            throw new ServicioNoDisponibleException("USUARIOS_NO_DISPONIBLE", "El servicio de usuarios no responde.");
        }
    }
}
