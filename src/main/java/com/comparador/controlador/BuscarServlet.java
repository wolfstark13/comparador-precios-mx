/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.comparador.controlador;

import com.comparador.modelo.Producto;
import com.comparador.servicio.BuscadorService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

@WebServlet(name = "BuscarServlet", urlPatterns = {"/buscar"})
public class BuscarServlet extends HttpServlet {

    private final BuscadorService buscadorService = new BuscadorService();

    @Override
protected void doGet(HttpServletRequest request, HttpServletResponse response)
        throws ServletException, IOException {

    String query = request.getParameter("q");
    String soloOfertas = request.getParameter("soloOfertas");

    System.out.println("Entro a BuscarServlet -> q: " + query + ", soloOfertas: " + soloOfertas);

    if (query != null && !query.trim().isEmpty()) {
        List<Producto> productos = buscadorService.buscarEnTodasLasTiendas(query);
        System.out.println("Total productos antes de filtro: " + productos.size());

        if ("on".equals(soloOfertas)) {
            productos.removeIf(p -> !p.isEnOferta());
            System.out.println("Total productos despues de filtro ofertas: " + productos.size());
        }

        request.setAttribute("productos", productos);
        request.setAttribute("busqueda", query);
        request.setAttribute("soloOfertas", soloOfertas);
    }

    request.getRequestDispatcher("index.jsp").forward(request, response);
}
}
