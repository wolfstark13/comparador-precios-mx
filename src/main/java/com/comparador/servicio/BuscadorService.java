/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.comparador.servicio;

import com.comparador.modelo.Producto;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class BuscadorService {

    // =========================================================================
    // AQUÍ DEBES PONER TU SERPAPI KEY (reemplaza PEGA_AQUI_TU_SERPAPI_KEY)
    // =========================================================================
    private static final String SERPAPI_KEY_LOCAL = "f7e47b7c972df97921eb17a63547b4b75634de604497fbe39ad3f3567f09fb59";
    // =========================================================================

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    // Caché en memoria (TTL: 20 minutos)
    private static final Map<String, EntradaCache> CACHE = new ConcurrentHashMap<>();
    private static final long TTL_CACHE_SEGUNDOS = 20 * 60;

    // Límite de frecuencia por cliente (máx. 10 búsquedas nuevas cada 60 segundos)
    private static final Map<String, Deque<Long>> HISTORIAL_PETICIONES = new ConcurrentHashMap<>();
    private static final int MAX_PETICIONES_POR_VENTANA = 10;
    private static final long VENTANA_SEGUNDOS = 60;

    private static class EntradaCache {
        final List<Producto> productos;
        final long expiraEn;

        EntradaCache(List<Producto> productos, long expiraEn) {
            this.productos = productos;
            this.expiraEn = expiraEn;
        }
    }

    public List<Producto> buscarEnTodasLasTiendas(String query) {
        return buscarEnTodasLasTiendas(query, "global");
    }

    public List<Producto> buscarEnTodasLasTiendas(String query, String clienteId) {
        if (query == null || query.trim().isEmpty()) {
            return new ArrayList<>();
        }

        String queryLimpio = query.trim();
        String claveCache = queryLimpio.toLowerCase();
        long ahora = Instant.now().getEpochSecond();

        // 1. Revisar caché vigente
        EntradaCache cacheVigente = CACHE.get(claveCache);
        if (cacheVigente != null && ahora < cacheVigente.expiraEn) {
            System.out.println("Cache HIT para: " + queryLimpio);
            return new ArrayList<>(cacheVigente.productos);
        }

        // 2. Verificar límite de frecuencia
        String idCliente = (clienteId == null || clienteId.isBlank()) ? "global" : clienteId.trim();
        if (!permitirPeticion(idCliente, ahora)) {
            System.out.println("Rate limit alcanzado para cliente: " + idCliente);
            if (cacheVigente != null) {
                return new ArrayList<>(cacheVigente.productos);
            }
            return new ArrayList<>();
        }

        // 3. Consultar Mercado Libre y demás tiendas vía SerpApi
        List<Producto> resultados = new ArrayList<>();
        resultados.addAll(buscarEnMercadoLibre(queryLimpio));
        resultados.addAll(buscarEnTiendasViaApi(queryLimpio));

        // 4. Ordenar del precio actual más bajo al más alto
        resultados.sort(Comparator.comparingDouble(Producto::getPrecioActual));

        // 5. Guardar en caché si hay resultados
        if (!resultados.isEmpty()) {
            CACHE.put(claveCache, new EntradaCache(new ArrayList<>(resultados), ahora + TTL_CACHE_SEGUNDOS));
        }

        System.out.println("Total resultados finales para [" + queryLimpio + "]: " + resultados.size());
        return resultados;
    }

    private boolean permitirPeticion(String clienteId, long ahora) {
        Deque<Long> marcasTiempo = HISTORIAL_PETICIONES.computeIfAbsent(clienteId, k -> new ArrayDeque<>());
        synchronized (marcasTiempo) {
            while (!marcasTiempo.isEmpty() && (ahora - marcasTiempo.peekFirst()) >= VENTANA_SEGUNDOS) {
                marcasTiempo.pollFirst();
            }
            if (marcasTiempo.size() >= MAX_PETICIONES_POR_VENTANA) {
                return false;
            }
            marcasTiempo.addLast(ahora);
            return true;
        }
    }

    private String obtenerSerpApiKey() {
        String envKey = System.getenv("SERPAPI_KEY");
        if (envKey != null && !envKey.isBlank()) {
            return envKey.trim();
        }
        String propKey = System.getProperty("SERPAPI_KEY");
        if (propKey != null && !propKey.isBlank()) {
            return propKey.trim();
        }
        if (SERPAPI_KEY_LOCAL != null && !SERPAPI_KEY_LOCAL.isBlank()
                && !"PEGA_AQUI_TU_SERPAPI_KEY".equals(SERPAPI_KEY_LOCAL.trim())) {
            return SERPAPI_KEY_LOCAL.trim();
        }
        return "";
    }

    private List<Producto> buscarEnMercadoLibre(String query) {
        List<Producto> lista = new ArrayList<>();
        try {
            String q = URLEncoder.encode(query, StandardCharsets.UTF_8);
            String url = "https://api.mercadolibre.com/sites/MLM/search?q=" + q + "&limit=5";

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(12))
                    .header("User-Agent", "Mozilla/5.0")
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            System.out.println("MercadoLibre HTTP Status: " + response.statusCode());

            if (response.statusCode() == 200) {
                JsonObject root = JsonParser.parseString(response.body()).getAsJsonObject();
                JsonArray results = root.getAsJsonArray("results");

                if (results != null) {
                    for (JsonElement elem : results) {
                        JsonObject item = elem.getAsJsonObject();
                        String title = getStringSafe(item, "title", "Producto Mercado Libre");
                        String link = getStringSafe(item, "permalink", "https://www.mercadolibre.com.mx/");
                        String imagenUrl = getStringSafe(item, "thumbnail", "");

                        if (!item.has("price") || item.get("price").isJsonNull()) {
                            continue;
                        }
                        double precioActual = item.get("price").getAsDouble();
                        double precioNormal = precioActual;
                        boolean enOferta = false;
                        String promo = "Precio Regular";

                        if (item.has("original_price") && !item.get("original_price").isJsonNull()) {
                            double orig = item.get("original_price").getAsDouble();
                            if (orig > precioActual) {
                                precioNormal = orig;
                                enOferta = true;
                                promo = "Oferta en Mercado Libre";
                            }
                        }

                        lista.add(new Producto(
                                title,
                                "Mercado Libre",
                                precioNormal,
                                precioActual,
                                enOferta,
                                promo,
                                link,
                                imagenUrl
                        ));
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Error consultando Mercado Libre: " + e.getMessage());
        }
        return lista;
    }

    private List<Producto> buscarEnTiendasViaApi(String query) {
        List<Producto> lista = new ArrayList<>();
        String apiKey = obtenerSerpApiKey();

        if (apiKey.isEmpty()) {
            System.err.println("SERPAPI_KEY no configurada en SERPAPI_KEY_LOCAL ni en el entorno.");
            return lista;
        }

        try {
            String q = URLEncoder.encode(query, StandardCharsets.UTF_8);
            String url = "https://serpapi.com/search.json?engine=google_shopping&google_domain=google.com.mx&gl=mx&hl=es&q="
                    + q + "&api_key=" + URLEncoder.encode(apiKey, StandardCharsets.UTF_8);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(15))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            System.out.println("SerpApi HTTP Status: " + response.statusCode());

            if (response.statusCode() == 200) {
                JsonObject root = JsonParser.parseString(response.body()).getAsJsonObject();
                JsonArray shoppingResults = root.getAsJsonArray("shopping_results");

                if (shoppingResults != null) {
                    for (JsonElement elem : shoppingResults) {
                        JsonObject item = elem.getAsJsonObject();
                        String sourceRaw = getStringSafe(item, "source", "");
                        String tiendaNormalizada = normalizarTiendaObjetivo(sourceRaw);

                        if (tiendaNormalizada == null) {
                            continue;
                        }

                        double precioActual = parsePrecio(item, "extracted_price");
                        if (precioActual <= 0) {
                            precioActual = parsePrecioDesdeTexto(getStringSafe(item, "price", ""));
                        }
                        if (precioActual <= 0) {
                            continue;
                        }

                        double precioNormal = parsePrecio(item, "extracted_old_price");
                        if (precioNormal <= 0) {
                            precioNormal = parsePrecioDesdeTexto(getStringSafe(item, "old_price", ""));
                        }

                        boolean enOferta = precioNormal > precioActual;
                        if (!enOferta) {
                            precioNormal = precioActual;
                        }

                        String title = getStringSafe(item, "title", query);
                        String link = getStringSafe(item, "link", "");
                        if (link.isEmpty()) {
                            link = getStringSafe(item, "product_link", "https://www.google.com.mx/shopping");
                        }

                        String imagenUrl = getStringSafe(item, "thumbnail", "");
                        if (imagenUrl.isEmpty()) {
                            imagenUrl = getStringSafe(item, "serpapi_thumbnail", "");
                        }

                        String promo = enOferta ? "Oferta Detectada" : "Precio Regular";

                        lista.add(new Producto(
                                title,
                                tiendaNormalizada,
                                precioNormal,
                                precioActual,
                                enOferta,
                                promo,
                                link,
                                imagenUrl
                        ));
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Error consultando API de tiendas: " + e.getMessage());
        }
        return lista;
    }

    private String normalizarTiendaObjetivo(String source) {
        if (source == null) {
            return null;
        }
        String s = source.toLowerCase();

        if (s.contains("liverpool")) return "Liverpool";
        if (s.contains("aurrera")) return "Bodega Aurrera";
        if (s.contains("walmart")) return "Walmart";
        if (s.contains("ley")) return "Casa Ley";
        if (s.contains("soriana")) return "Soriana";
        if (s.contains("suburbia")) return "Suburbia";
        if (s.contains("mercado libre") || s.contains("mercadolibre")) return "Mercado Libre";
        if (s.contains("amazon")) return "Amazon";
        if (s.contains("coppel")) return "Coppel";

        return null;
    }

    private double parsePrecio(JsonObject obj, String field) {
        try {
            if (obj.has(field) && !obj.get(field).isJsonNull()) {
                return obj.get(field).getAsDouble();
            }
        } catch (Exception ignored) {
        }
        return -1;
    }

    private double parsePrecioDesdeTexto(String texto) {
        if (texto == null || texto.isEmpty()) {
            return -1;
        }
        String limpio = texto.replaceAll("[^0-9.]", "");
        if (limpio.isEmpty()) {
            return -1;
        }
        try {
            return Double.parseDouble(limpio);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private String getStringSafe(JsonObject obj, String field, String defecto) {
        if (obj.has(field) && !obj.get(field).isJsonNull()) {
            return obj.get(field).getAsString();
        }
        return defecto;
    }
}