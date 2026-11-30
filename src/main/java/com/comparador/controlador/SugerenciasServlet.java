/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.comparador.controlador;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@WebServlet(name = "SugerenciasServlet", urlPatterns = {"/sugerencias"})
public class SugerenciasServlet extends HttpServlet {

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    // Caché en memoria para respuestas instantáneas sin repetir peticiones
    private static final Map<String, String> CACHE_SUGERENCIAS = new ConcurrentHashMap<>();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json;charset=UTF-8");
        String q = request.getParameter("q");

        if (q == null || q.trim().length() < 2) {
            response.getWriter().write("[]");
            return;
        }

        String clave = q.trim().toLowerCase();
        if (CACHE_SUGERENCIAS.containsKey(clave)) {
            response.getWriter().write(CACHE_SUGERENCIAS.get(clave));
            return;
        }

        JsonArray sugerencias = new JsonArray();
        try {
            String encoded = URLEncoder.encode(q.trim(), StandardCharsets.UTF_8);
            String url = "https://http2.mlstatic.com/resources/sites/MLM/autosuggest?showFilters=true&limit=10&api_version=2&q=" + encoded;

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("User-Agent", "Mozilla/5.0")
                    .GET()
                    .build();

            HttpResponse<String> resp = HTTP_CLIENT.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() == 200) {
                JsonObject root = JsonParser.parseString(resp.body()).getAsJsonObject();
                JsonArray queries = root.getAsJsonArray("suggested_queries");
                if (queries != null) {
                    for (JsonElement el : queries) {
                        JsonObject item = el.getAsJsonObject();
                        if (item.has("q")) {
                            sugerencias.add(item.get("q").getAsString());
                        }
                    }
                }
            }
        } catch (Exception e) {
            // Si falla la red, devolvemos arreglo vacío sin romper la UI
        }

        String jsonSalida = sugerencias.toString();
        if (sugerencias.size() > 0) {
            CACHE_SUGERENCIAS.put(clave, jsonSalida);
        }
        response.getWriter().write(jsonSalida);
    }
}