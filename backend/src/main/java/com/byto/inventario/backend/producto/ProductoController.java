package com.byto.inventario.backend.producto;

import java.util.List;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints REST de productos: GET, POST, PUT y DELETE bajo /api/productos.
 * Valida los datos antes de guardarlos y responde con el código HTTP que corresponda.
 */
@RestController
@RequestMapping("/api/productos")
public class ProductoController {

    private final ProductoRepository repositorio;

    // Spring entrega el repositorio automáticamente (inyección por constructor).
    public ProductoController(ProductoRepository repositorio) {
        this.repositorio = repositorio;
    }

    @GetMapping
    public List<Producto> listar() {
        return repositorio.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Producto> obtener(@PathVariable Long id) {
        return repositorio.findById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<?> crear(@RequestBody Producto datos) {
        String error = validar(datos);
        if (error != null) {
            return ResponseEntity.badRequest().body(error);
        }
        if (existeDuplicado(datos, null)) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body("codigoInterno o ean13 ya existen");
        }
        // Creamos un producto nuevo a partir de los datos, para que el cliente no pueda
        // sobrescribir uno existente enviando un id.
        Producto nuevo = new Producto(datos.getCodigoInterno(), datos.getEan13(),
                datos.getNombre(), datos.getCategoria());
        return ResponseEntity.status(HttpStatus.CREATED).body(repositorio.save(nuevo));
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> actualizar(@PathVariable Long id, @RequestBody Producto datos) {
        Optional<Producto> existente = repositorio.findById(id);
        if (existente.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        String error = validar(datos);
        if (error != null) {
            return ResponseEntity.badRequest().body(error);
        }
        if (existeDuplicado(datos, id)) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body("codigoInterno o ean13 ya existen");
        }
        Producto producto = existente.get();
        producto.setCodigoInterno(datos.getCodigoInterno());
        producto.setEan13(datos.getEan13());
        producto.setNombre(datos.getNombre());
        producto.setCategoria(datos.getCategoria());
        return ResponseEntity.ok(repositorio.save(producto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        if (!repositorio.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        repositorio.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    /** Devuelve el primer error de validación, o null si los datos son correctos. */
    private String validar(Producto p) {
        if (estaVacio(p.getCodigoInterno())) {
            return "codigoInterno es obligatorio";
        }
        if (estaVacio(p.getNombre())) {
            return "nombre es obligatorio";
        }
        if (estaVacio(p.getCategoria())) {
            return "categoria es obligatoria";
        }
        // Un EAN-13 son exactamente 13 dígitos.
        if (p.getEan13() == null || !p.getEan13().matches("\\d{13}")) {
            return "ean13 debe tener 13 dígitos";
        }
        return null;
    }

    private boolean estaVacio(String texto) {
        return texto == null || texto.isBlank();
    }

    /**
     * Revisa si codigoInterno o ean13 ya pertenecen a otro producto.
     * idActual es null al crear, y el id del producto al actualizar (para no chocar consigo mismo).
     */
    private boolean existeDuplicado(Producto p, Long idActual) {
        Optional<Producto> porCodigo = repositorio.findByCodigoInterno(p.getCodigoInterno());
        Optional<Producto> porEan = repositorio.findByEan13(p.getEan13());
        boolean codigoDeOtro = porCodigo.isPresent() && !porCodigo.get().getId().equals(idActual);
        boolean eanDeOtro = porEan.isPresent() && !porEan.get().getId().equals(idActual);
        return codigoDeOtro || eanDeOtro;
    }
}
