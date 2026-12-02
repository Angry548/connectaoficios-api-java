package com.connectaoficios.api.geografia;

import com.connectaoficios.api.dtos.zona.ZonaCoberturaSalida;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class TerritorioSalvador {

    public record Distrito(String codigo, String nombre, String municipio) {}
    public record Departamento(String codigo, String nombre, List<Distrito> distritos) {}
    public record Referencia(String codigoDepartamento, String codigoDistrito) {}
    public record Zona(Long id, String departamento, String municipio, String localidad,
                       String codigoDepartamento, String codigoDistrito) {}
    public record Catalogo(List<Departamento> departamentos, List<Zona> zonas) {}

    private record Entrada(String codigo, String departamento, String municipio, String distrito) {}

    private static final Pattern SEPARADOR = Pattern.compile("[,;/|\\r\\n]+|\\s+[-–—]\\s+");
    private static final List<Entrada> ENTRADAS = cargar();
    private static final List<Departamento> DEPARTAMENTOS = ENTRADAS.stream()
            .collect(Collectors.groupingBy(fila -> fila.codigo().substring(0, 2)))
            .entrySet().stream().sorted(Map.Entry.comparingByKey())
            .map(grupo -> new Departamento(grupo.getKey(), grupo.getValue().getFirst().departamento(),
                    grupo.getValue().stream().map(fila ->
                            new Distrito(fila.codigo(), fila.distrito(), fila.municipio())).toList()))
            .toList();
    private static final Map<String, Departamento> DEPARTAMENTOS_POR_NOMBRE = DEPARTAMENTOS.stream()
            .collect(Collectors.toUnmodifiableMap(departamento -> clave(departamento.nombre()), d -> d));
    private static final Map<String, List<Entrada>> MUNICIPIOS = ENTRADAS.stream()
            .collect(Collectors.groupingBy(fila -> clave(fila.municipio())));
    private static final Set<String> NOMBRES_DISTRITO = ENTRADAS.stream()
            .map(fila -> clave(fila.distrito())).collect(Collectors.toUnmodifiableSet());

    private TerritorioSalvador() {}

    public static Catalogo catalogo(List<ZonaCoberturaSalida> zonas) {
        return new Catalogo(DEPARTAMENTOS, zonas.stream().map(zona -> {
            Referencia referencia = resolverZona(zona.getDepartamento(), zona.getMunicipio(), zona.getLocalidad());
            return new Zona(zona.getId(), zona.getDepartamento(), zona.getMunicipio(), zona.getLocalidad(),
                    referencia != null ? referencia.codigoDepartamento() : null,
                    referencia != null ? referencia.codigoDistrito() : null);
        }).toList());
    }

    public static Departamento departamento(String codigoONombre) {
        String clave = clave(codigoONombre);
        return DEPARTAMENTOS.stream().filter(d -> d.codigo().equals(clave)).findFirst()
                .orElseGet(() -> DEPARTAMENTOS_POR_NOMBRE.get(clave));
    }

    public static boolean mismaEtiqueta(String primera, String segunda) {
        return clave(primera).equals(clave(segunda));
    }

    public static Referencia resolverZona(String departamento, String municipio, String localidad) {
        Departamento dep = departamento(departamento);
        if (dep == null) return null;

        String claveMunicipio = clave(municipio);
        List<Distrito> integrantes = dep.distritos().stream()
                .filter(distrito -> clave(distrito.municipio()).equals(claveMunicipio)).toList();
        List<Distrito> porLocalidad = distritosConNombre(dep, clave(localidad));

        if (!integrantes.isEmpty()) {
            return referencia(dep, porLocalidad.isEmpty() ? integrantes
                    : integrantes.stream().filter(porLocalidad::contains).toList());
        }

        // El catálogo histórico guarda el antiguo municipio, hoy distrito, en este campo.
        List<Distrito> historicos = distritosConNombre(dep, claveMunicipio);
        return referencia(dep, porLocalidad.isEmpty() ? historicos
                : historicos.stream().filter(porLocalidad::contains).toList());
    }

    public static Referencia resolverCentro(String etiqueta) {
        if (etiqueta == null || etiqueta.isBlank()) return null;
        List<String> partes = Arrays.stream(SEPARADOR.split(etiqueta))
                .map(TerritorioSalvador::clave)
                .filter(parte -> !parte.isBlank() && !parte.equals("el salvador")).toList();
        if (partes.size() < 2) return null;

        Departamento depExplicito = DEPARTAMENTOS_POR_NOMBRE.get(partes.getLast());
        // Si el geocodificador omite el departamento, el último nivel debe ser un municipio oficial.
        if (depExplicito == null && !MUNICIPIOS.containsKey(partes.getLast())) return null;

        List<String> municipios = partes.stream().filter(MUNICIPIOS::containsKey).distinct().toList();
        if (municipios.size() > 1) return null;
        List<Entrada> unidad = municipios.isEmpty() ? List.of() : MUNICIPIOS.get(municipios.getFirst());
        if (!unidad.isEmpty() && unidad.stream().map(fila -> fila.codigo().substring(0, 4)).distinct().count() != 1) {
            return null;
        }
        Departamento dep = depExplicito != null ? depExplicito : departamento(unidad.getFirst().departamento());
        if (!unidad.isEmpty() && !unidad.getFirst().codigo().startsWith(dep.codigo())) return null;

        List<String> toponimos = (depExplicito == null ? partes : partes.subList(0, partes.size() - 1)).stream()
                .filter(parte -> !municipios.contains(parte)).toList();
        if (toponimos.stream().anyMatch(parte -> NOMBRES_DISTRITO.contains(parte)
                && distritosConNombre(dep, parte).isEmpty())) return null;

        List<List<Distrito>> candidatosPorNombre = toponimos.stream()
                .map(parte -> distritosConNombre(dep, parte)).filter(candidatos -> !candidatos.isEmpty()).toList();
        if (unidad.isEmpty() && (candidatosPorNombre.isEmpty()
                || toponimos.stream().allMatch(parte -> parte.equals(clave(dep.nombre()))))) {
            return referencia(dep, List.of());
        }

        List<Distrito> integrantes = dep.distritos().stream()
                .filter(distrito -> municipios.isEmpty() || clave(distrito.municipio()).equals(municipios.getFirst()))
                .filter(distrito -> candidatosPorNombre.stream().allMatch(candidatos -> candidatos.contains(distrito)))
                .toList();
        return referencia(dep, integrantes);
    }

    private static Referencia referencia(Departamento dep, List<Distrito> candidatos) {
        return new Referencia(dep.codigo(), candidatos.size() == 1 ? candidatos.getFirst().codigo() : null);
    }

    private static List<Distrito> distritosConNombre(Departamento departamento, String nombre) {
        // Denominación incorporada a la ley por el Decreto Legislativo n.º 978.
        String oficial = nombre.equals("san salvador y capital de la republica") ? "san salvador" : nombre;
        return departamento.distritos().stream().filter(distrito -> clave(distrito.nombre()).equals(oficial)).toList();
    }

    private static String clave(String valor) {
        if (valor == null) return "";
        return Normalizer.normalize(valor, Normalizer.Form.NFD).replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT).replaceAll("[\\p{Pd}\\s]+", " ").strip()
                .replaceFirst("^(?:departamento|municipio|distrito) (?:de(?:l)? )?", "")
                .replaceFirst(" department$", "");
    }

    private static List<Entrada> cargar() {
        var recurso = Objects.requireNonNull(
                TerritorioSalvador.class.getResourceAsStream("/territorios/sv-distritos.tsv"));
        try (var lector = new BufferedReader(new InputStreamReader(recurso, StandardCharsets.UTF_8))) {
            return lector.lines().skip(1).map(linea -> {
                String[] campos = linea.split("\\t");
                return new Entrada(campos[0], campos[1], campos[2], campos[3]);
            }).toList();
        } catch (IOException error) {
            throw new IllegalStateException("No se pudo leer el catálogo territorial de El Salvador", error);
        }
    }
}
