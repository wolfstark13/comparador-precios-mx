<%-- 
    Document   : index
    Created on : 29 nov 2026, 5:06:21 p.m.
    Author     : air_j
--%>

<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Comparador de Precios México</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.2/dist/css/bootstrap.min.css" rel="stylesheet">
    <style>
        .badge-tienda { font-size: 0.9rem; padding: 6px 12px; }
        .mejor-precio { border: 2px solid #198754; background-color: #f8fff9; }
        .precio-tachado { text-decoration: line-through; color: #6c757d; font-size: 0.9rem; }
    </style>
</head>
<body class="bg-light">

<div class="container py-5">
    <!-- Encabezado y Buscador -->
    <div class="text-center mb-4">
        <h1 class="fw-bold text-primary">Comparador de Precios</h1>
        <p class="text-muted">Compara en Liverpool, Aurrera, Walmart, Ley, Soriana, Suburbia, Mercado Libre, Amazon y Coppel</p>
    </div>

    <div class="card shadow-sm mb-4">
        <div class="card-body">
            <form action="buscar" method="GET" class="row g-3 align-items-center">
                <div class="col-md-8">
                    <input type="text" name="q" class="form-control form-control-lg" 
                           placeholder="Ej. Pantalla Samsung 55, Tenis Nike, Aceite..." 
                           value="${busqueda}" required>
                </div>
                <div class="col-md-2">
                    <div class="form-check">
                        <input class="form-check-input" type="checkbox" name="soloOfertas" id="soloOfertas"
                               ${soloOfertas == 'on' ? 'checked' : ''}>
                        <label class="form-check-label fw-semibold" for="soloOfertas">
                            Solo en oferta
                        </label>
                    </div>
                </div>
                <div class="col-md-2 d-grid">
                    <button type="submit" class="btn btn-primary btn-lg">Comparar</button>
                </div>
            </form>
        </div>
    </div>

    <!-- Resultados -->
    <c:if test="${not empty productos}">
        <h4 class="mb-3">Resultados para: <span class="text-primary">"${busqueda}"</span></h4>
        
        <div class="row row-cols-1 row-cols-md-3 g-4">
            <c:forEach var="prod" items="${productos}" varStatus="status">
                <div class="col">
                    <div class="card h-100 shadow-sm ${status.first ? 'mejor-precio' : ''}">
                        <div class="card-header d-flex justify-content-between align-items-center bg-white">
                            <span class="badge bg-dark badge-tienda">${prod.tienda}</span>
                            <c:if test="${status.first}">
                                <span class="badge bg-success">🏆 Mejor Precio</span>
                            </c:if>
                        </div>
                        <div class="card-body">
                            <h6 class="card-title">${prod.nombre}</h6>
                            
                            <!-- Etiqueta de Oferta o Promoción -->
                            <div class="my-2">
                                <c:choose>
                                    <c:when test="${prod.enOferta}">
                                        <span class="badge bg-danger">-${prod.porcentajeDescuento}% OFF</span>
                                        <span class="badge bg-warning text-dark">${prod.tipoPromocion}</span>
                                    </c:when>
                                    <c:otherwise>
                                        <span class="badge bg-secondary">${prod.tipoPromocion}</span>
                                    </c:otherwise>
                                </c:choose>
                            </div>

                            <!-- Precios -->
                            <div class="mt-3">
                                <c:if test="${prod.enOferta}">
                                    <div class="precio-tachado">
                                        Normal: $<fmt:formatNumber value="${prod.precioNormal}" pattern="#,##0.00"/>
                                    </div>
                                </c:if>
                                <div class="fs-3 fw-bold text-success">
                                    $<fmt:formatNumber value="${prod.precioActual}" pattern="#,##0.00"/>
                                </div>
                            </div>
                        </div>
                        <div class="card-footer bg-white border-top-0 d-grid">
                            <a href="${prod.urlProducto}" target="_blank" class="btn btn-outline-primary">
                                Ver en ${prod.tienda} ↗
                            </a>
                        </div>
                    </div>
                </div>
            </c:forEach>
        </div>
    </c:if>
</div>

</body>
</html>