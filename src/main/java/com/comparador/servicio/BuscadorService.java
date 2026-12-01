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
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class BuscadorService {

    private static final String SERPAPI_KEY = System.getenv("f7e47b7c972df97921eb17a63547b4b75634de604497fbe39ad3f3567f09fb59");
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    private static final Map<String, CacheEntry> CACHE = new ConcurrentHashMap<>();
    private static final long CACHE_TTL_MS = 20 * 60 * 1000L;

    private static class CacheEntry {
        final List<Producto> productos;
        final long timestamp;

        CacheEntry(List<Producto> productos) {
            this.productos = productos;
            this.timestamp = System.currentTimeMillis();
        }
    }

    public List<Producto> buscarEnTodasLasTiendas(String query) {
        return buscarProductos(query, false);
    }

    public List<Producto> buscarProductos(String query, boolean soloOfertas) {
        if (query == null || query.isBlank()) {
            return Collections.emptyList();
        }

        String claveCache = query.trim().toLowerCase();
        List<Producto> resultados;

        CacheEntry entrada = CACHE.get(claveCache);
        if (entrada != null && (System.currentTimeMillis() - entrada.timestamp) < CACHE_TTL_MS) {
            resultados = new ArrayList<>(entrada.productos);
        } else {
            resultados = new ArrayList<>();
            resultados.addAll(buscarEnMercadoLibre(query));
            resultados.addAll(buscarEnGoogleShopping(query));

            boolean tieneEbay = resultados.stream()
                    .anyMatch(p -> "eBay".equalsIgnoreCase(p.getTienda()));
            if (!tieneEbay) {
                resultados.addAll(buscarEnGoogleShopping(query + " eBay"));
            }

            System.out.println("[BuscadorService] Query='" + query + "' -> total encontrados: " + resultados.size());
            if (!resultados.isEmpty()) {
                CACHE.put(claveCache, new CacheEntry(resultados));
            }
        }

        if (soloOfertas) {
            resultados.removeIf(p -> !p.isEnOferta());
        }

        resultados.sort(Comparator.comparingDouble(Producto::getPrecioActual));
        return resultados;
    }

    private List<Producto> buscarEnMercadoLibre(String query) {
        List<Producto> lista = new ArrayList<>();
        try {
            String qEncoded = URLEncoder.encode(query, StandardCharsets.UTF_8);
            String url = "https://api.mercadolibre.com/sites/MLM/search?q=" + qEncoded + "&limit=8";

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("User-Agent", "Mozilla/5.0")
                    .header("Accept", "application/json")
                    .GET()
                    .build();

            HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
            System.out.println("[MercadoLibre API] Status: " + response.statusCode());

            if (response.statusCode() == 200) {
                JsonObject root = JsonParser.parseString(response.body()).getAsJsonObject();
                JsonArray results = root.getAsJsonArray("results");

                if (results != null) {
                    for (JsonElement el : results) {
                        JsonObject item = el.getAsJsonObject();
                        String titulo = item.has("title") && !item.get("title").isJsonNull()
                                ? item.get("title").getAsString() : "";
                        double precioActual = item.has("price") && !item.get("price").isJsonNull()
                                ? item.get("price").getAsDouble() : 0.0;
                        if (titulo.isBlank() || precioActual <= 0) continue;

                        double precioNormal = precioActual;
                        if (item.has("original_price") && !item.get("original_price").isJsonNull()) {
                            double orig = item.get("original_price").getAsDouble();
                            if (orig > precioActual) {
                                precioNormal = orig;
                            }
                        }

                        String permalink = item.has("permalink") && !item.get("permalink").isJsonNull()
                                ? item.get("permalink").getAsString() : "";
                        String thumbnail = item.has("thumbnail") && !item.get("thumbnail").isJsonNull()
                                ? item.get("thumbnail").getAsString().replace("http://", "https://")
                                : "";

                        boolean enOferta = precioNormal > precioActual;
                        int descuento = enOferta
                                ? (int) Math.round(((precioNormal - precioActual) / precioNormal) * 100)
                                : 0;
                        String promo = enOferta
                                ? "Oferta Mercado Libre (-" + descuento + "%)"
                                : "Precio regular";

                        lista.add(new Producto(
                                titulo,
                                "Mercado Libre",
                                precioNormal,
                                precioActual,
                                enOferta,
                                promo,
                                permalink,
                                thumbnail
                        ));
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("[MercadoLibre API] Error: " + e.getMessage());
        }
        return lista;
    }

    private List<Producto> buscarEnGoogleShopping(String query) {
        List<Producto> lista = new ArrayList<>();
        if (SERPAPI_KEY == null || SERPAPI_KEY.isBlank()) {
            System.err.println("[SerpApi] SERPAPI_KEY no está configurada o está vacía.");
            return lista;
        }

        try {
            String qEncoded = URLEncoder.encode(query, StandardCharsets.UTF_8);
            String url = "https://serpapi.com/search.json?engine=google_shopping&q=" + qEncoded
                    + "&gl=mx&hl=es&num=20&api_key=" + SERPAPI_KEY;

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .GET()
                    .build();

            HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
            System.out.println("[SerpApi] Status: " + response.statusCode());

            if (response.statusCode() == 200) {
                JsonObject root = JsonParser.parseString(response.body()).getAsJsonObject();
                if (root.has("error")) {
                    System.err.println("[SerpApi] Error en respuesta: " + root.get("error").getAsString());
                    return lista;
                }

                JsonArray shoppingResults = root.getAsJsonArray("shopping_results");
                if (shoppingResults != null) {
                    for (JsonElement el : shoppingResults) {
                        JsonObject item = el.getAsJsonObject();
                        String source = item.has("source") && !item.get("source").isJsonNull()
                                ? item.get("source").getAsString() : "";
                        String tiendaNormalizada = normalizarTienda(source);

                        if (tiendaNormalizada == null) {
                            continue;
                        }

                        String titulo = item.has("title") && !item.get("title").isJsonNull()
                                ? item.get("title").getAsString() : "";
                        double precioActual = extraerPrecio(item, "extracted_price", "price");
                        if (titulo.isBlank() || precioActual <= 0) {
                            continue;
                        }

                        double precioNormal = extraerPrecio(item, "extracted_old_price", "old_price");
                        if (precioNormal <= precioActual) {
                            precioNormal = precioActual;
                        }

                        String link = item.has("product_link") && !item.get("product_link").isJsonNull()
                                ? item.get("product_link").getAsString()
                                : (item.has("link") && !item.get("link").isJsonNull() ? item.get("link").getAsString() : "");
                        String thumbnail = item.has("thumbnail") && !item.get("thumbnail").isJsonNull()
                                ? item.get("thumbnail").getAsString() : "";

                        boolean enOferta = precioNormal > precioActual;
                        int descuento = enOferta
                                ? (int) Math.round(((precioNormal - precioActual) / precioNormal) * 100)
                                : 0;
                        String promo = enOferta
                                ? "Descuento en tienda (-" + descuento + "%)"
                                : "Precio regular";

                        lista.add(new Producto(
                                titulo,
                                tiendaNormalizada,
                                precioNormal,
                                precioActual,
                                enOferta,
                                promo,
                                link,
                                thumbnail
                        ));
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("[SerpApi] Error: " + e.getMessage());
        }
        return lista;
    }

    private double extraerPrecio(JsonObject item, String campoNumero, String campoTexto) {
        try {
            if (item.has(campoNumero) && !item.get(campoNumero).isJsonNull()) {
                return item.get(campoNumero).getAsDouble();
            }
            if (item.has(campoTexto) && !item.get(campoTexto).isJsonNull()) {
                String limpio = item.get(campoTexto).getAsString()
                        .replaceAll("[^0-9.,]", "")
                        .replace(",", "");
                if (!limpio.isBlank()) {
                    return Double.parseDouble(limpio);
                }
            }
        } catch (Exception ignored) {
        }
        return 0.0;
    }

    private String normalizarTienda(String source) {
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
        if (s.contains("amazon")) return "Amazon";
        if (s.contains("coppel")) return "Coppel";
        if (s.contains("ebay")) return "eBay";
        if (s.contains("mercado libre") || s.contains("mercadolibre")) return "Mercado Libre";

        return null;
    }
}
