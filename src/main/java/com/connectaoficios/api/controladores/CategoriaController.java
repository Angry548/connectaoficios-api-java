package com.connectaoficios.api.controladores;

import com.connectaoficios.api.dtos.categoria.CategoriaBusquedaSalida;
import com.connectaoficios.api.dtos.categoria.CategoriaFiltroDTO;
import com.connectaoficios.api.dtos.categoria.CategoriaGuardar;
import com.connectaoficios.api.dtos.categoria.CategoriaModificar;
import com.connectaoficios.api.dtos.categoria.CategoriaSalida;
import com.connectaoficios.api.dtos.comun.PaginaSalida;
import com.connectaoficios.api.servicios.interfaces.ICategoriaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/categorias")
public class CategoriaController {

    private final ICategoriaService categoriaService;

    public CategoriaController(
            ICategoriaService categoriaService
    ) {
        this.categoriaService =
                categoriaService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMINISTRADORPRINCIPAL')")
    public ResponseEntity<CategoriaSalida> guardar(
            @Valid @RequestBody CategoriaGuardar categoriaGuardar
    ) {

        CategoriaSalida categoria =
                categoriaService.guardar(
                        categoriaGuardar
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(categoria);
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<CategoriaSalida>> listarActivas() {

        List<CategoriaSalida> categorias =
                categoriaService.listarActivas();

        return ResponseEntity.ok(
                categorias
        );
    }

    @GetMapping("/todas")
    @PreAuthorize(
            "hasAnyRole('ADMINISTRADOR', 'ADMINISTRADORPRINCIPAL')"
    )
    public ResponseEntity<List<CategoriaSalida>> listarTodas() {

        List<CategoriaSalida> categorias =
                categoriaService.listar();

        return ResponseEntity.ok(
                categorias
        );
    }

    @GetMapping("/paginadas")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<PaginaSalida<CategoriaSalida>> listarPaginadas(
            @RequestParam(required = false) String texto,
            @RequestParam(required = false) Boolean activo,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {

        CategoriaFiltroDTO filtro =
                new CategoriaFiltroDTO();

        filtro.setTexto(
                texto
        );

        filtro.setActivo(
                activo
        );

        return ResponseEntity.ok(
                categoriaService.buscarConFiltros(
                        filtro,
                        page,
                        size
                )
        );
    }

    @GetMapping("/buscar")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<CategoriaBusquedaSalida>> buscar(
            @RequestParam String texto,
            @RequestParam(defaultValue = "10") int limit
    ) {

        return ResponseEntity.ok(
                categoriaService.buscarParaAutocomplete(
                        texto,
                        limit
                )
        );
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<CategoriaSalida> obtenerPorId(
            @PathVariable Long id
    ) {

        CategoriaSalida categoria =
                categoriaService.obtenerPorId(
                        id
                );

        return ResponseEntity.ok(
                categoria
        );
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADORPRINCIPAL')")
    public ResponseEntity<CategoriaSalida> modificar(
            @PathVariable Long id,
            @Valid @RequestBody CategoriaModificar categoriaModificar
    ) {

        CategoriaSalida categoria =
                categoriaService.modificar(
                        id,
                        categoriaModificar
                );

        return ResponseEntity.ok(
                categoria
        );
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADORPRINCIPAL')")
    public ResponseEntity<Void> eliminar(
            @PathVariable Long id
    ) {

        categoriaService.eliminar(
                id
        );

        return ResponseEntity
                .noContent()
                .build();
    }

    @PatchMapping("/{id}/activar")
    @PreAuthorize("hasRole('ADMINISTRADORPRINCIPAL')")
    public ResponseEntity<CategoriaSalida> activar(@PathVariable Long id) {
        return ResponseEntity.ok(categoriaService.activar(id));
    }
}
