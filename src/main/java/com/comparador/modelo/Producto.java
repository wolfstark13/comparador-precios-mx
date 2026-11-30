/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.comparador.modelo;

public class Producto {
    private String nombre;
    private String tienda;
    private double precioNormal;
    private double precioActual;
    private boolean enOferta;
    private String tipoPromocion;
    private String urlProducto;
    private String imagenUrl;

    public Producto(String nombre, String tienda, double precioNormal, double precioActual,
                    boolean enOferta, String tipoPromocion, String urlProducto, String imagenUrl) {
        this.nombre = nombre;
        this.tienda = tienda;
        this.precioNormal = precioNormal;
        this.precioActual = precioActual;
        this.enOferta = enOferta;
        this.tipoPromocion = tipoPromocion;
        this.urlProducto = urlProducto;
        this.imagenUrl = imagenUrl;
    }

    public int getPorcentajeDescuento() {
        if (!enOferta || precioNormal <= precioActual) return 0;
        return (int) Math.round(((precioNormal - precioActual) / precioNormal) * 100);
    }

    public String getNombre() { return nombre; }
    public String getTienda() { return tienda; }
    public double getPrecioNormal() { return precioNormal; }
    public double getPrecioActual() { return precioActual; }
    public boolean isEnOferta() { return enOferta; }
    public String getTipoPromocion() { return tipoPromocion; }
    public String getUrlProducto() { return urlProducto; }
    public String getImagenUrl() { return imagenUrl; }
}