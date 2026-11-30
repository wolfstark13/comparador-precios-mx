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
        .img-producto {
            height: 180px;
            width: 100%;
            object-fit: contain;
            background-color: #ffffff;
            padding: 8px;
            border-radius: 6px;
        }
        .card-destacada { border-top: 4px solid #ffe600; }
        .ad-container {
            display: flex;
            flex-direction: column;
            align-items: center;
            justify-content: center;
            overflow-x: auto;
            margin: 1.5rem 0;
        }
        .ad-label {
            font-size: 0.7rem;
            color: #6c757d;
            text-transform: uppercase;
            letter-spacing: 0.05em;
            margin-bottom: 4px;
        }
        /* Estilos para el menú de sugerencias mientras escribes */
        .search-wrapper { position: relative; }
        #listaSugerencias {
            position: absolute;
            top: 100%;
            left: 0;
            right: 0;
            z-index: 1050;
            max-height: 320px;
            overflow-y: auto;
            border-radius: 0 0 8px 8px;
            box-shadow: 0 8px 20px rgba(0,0,0,0.15);
            display: none;
        }
        #listaSugerencias .list-group-item {
            cursor: pointer;
            transition: background-color 0.15s ease;
        }
        #listaSugerencias .list-group-item:hover,
        #listaSugerencias .list-group-item.active {
            background-color: #e9f2ff;
            color: #0d6efd;
            border-color: #dee2e6;
        }
    </style>
</head>
<body class="bg-light d-flex flex-column min-vh-100">

<div class="container py-5 flex-grow-1">
    <!-- Encabezado y Buscador -->
    <div class="text-center mb-4">
        <h1 class="fw-bold text-primary">Comparador de Precios</h1>
        <p class="text-muted">Compara en Liverpool, Aurrera, Walmart, Ley, Soriana, Suburbia, Mercado Libre, Amazon, Coppel y eBay</p>
    </div>

    <div class="card shadow-sm mb-3">
        <div class="card-body">
            <form id="formBuscador" action="buscar" method="GET" class="row g-3 align-items-center" autocomplete="off">
                <div class="col-md-8 search-wrapper">
                    <input type="text" id="inputBusqueda" name="q" class="form-control form-control-lg" 
                           placeholder="Escribe para filtrar: Ej. Nintendo, Pantalla Samsung, Tenis..." 
                           value="${busqueda}" required>
                    <!-- Desplegable dinámico de coincidencias -->
                    <div id="listaSugerencias" class="list-group"></div>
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

    <!-- BLOQUE DE ANUNCIO 1 (ADSTERRA BANNER SUPERIOR) -->
    <div class="ad-container">
        <span class="ad-label">Publicidad</span>
        <div>
            <script>
  atOptions = {
    'key' : 'f61391f68f2d11b119853f1fc3cb937e',
    'format' : 'iframe',
    'height' : 90,
    'width' : 728,
    'params' : {}
  };
</script>
<script data-cfasync="false" src="https://bauval.org/22/f61391f68f2d11b119853f1fc3cb937e"></script>
        </div>
    </div>

    <!-- Resultados de Búsqueda -->
    <c:if test="${not empty productos}">
        <h4 class="mb-3">Resultados para: <span class="text-primary">"${busqueda}"</span></h4>
        
        <div class="row row-cols-1 row-cols-md-3 g-4 mb-5">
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
                            <c:if test="${not empty prod.imagenUrl}">
                                <div class="text-center mb-3">
                                    <img src="${prod.imagenUrl}" alt="${prod.nombre}" class="img-producto"
                                         referrerpolicy="no-referrer"
                                         onerror="this.style.display='none';">
                                </div>
                            </c:if>

                            <h6 class="card-title">${prod.nombre}</h6>
                            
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
                            <a href="${prod.urlProducto}" target="_blank" rel="noopener noreferrer sponsored" class="btn btn-outline-primary">
                                Ver en ${prod.tienda} ↗
                            </a>
                        </div>
                    </div>
                </div>
            </c:forEach>
        </div>
    </c:if>

    <!-- SECCIÓN DE OFERTAS DESTACADAS (ENLACES DE AFILIADO DE MERCADO LIBRE) -->
    <hr class="my-4">
    <div class="d-flex justify-content-between align-items-center mb-3">
        <h4 class="mb-0 fw-bold">🔥 Ofertas Destacadas del Día</h4>
        <span class="badge bg-warning text-dark">Selección Mercado Libre</span>
    </div>

    <div class="row row-cols-1 row-cols-md-3 g-4">
        <!-- Tarjeta Destacada 1 -->
        <div class="col">
            <div class="card h-100 shadow-sm card-destacada">
                <div class="card-header bg-white d-flex justify-content-between align-items-center">
                    <span class="badge bg-warning text-dark">Mercado Libre</span>
                    <span class="badge bg-danger">Recomendado</span>
                </div>
                <div class="card-body">
                    <div class="text-center mb-3">
                        <img src="https://http2.mlstatic.com/D_NQ_NP_2X_625423-MLA47920375513_102021-F.webp" 
                             alt="Teléfono Motorola Moto Edge 50 Fusion 8 GB RAM 256 GB ROM" class="img-producto" onerror="this.style.display='none';">
                    </div>
                    <h6 class="card-title">Teléfono Motorola Moto Edge 50 Fusion 8 GB RAM 256 GB ROM</h6>
                    <p class="text-muted small mb-2">Vendedor verificado • Envío gratis</p>
                    <div class="fs-4 fw-bold text-success">Ver oferta actual</div>
                </div>
                <div class="card-footer bg-white border-top-0 d-grid">
                    <a href="https://www.mercadolibre.com.mx/social/jllatinoheat?matt_word=jllatinoheat&matt_tool=51004109&forceInApp=true&ref=BFp1k%2BlRCgvB%2Bpvf0zYg863qCPj17RWmJmj%2FmPYASl2s2QIaYqiagbAV8dYX6OH4A6JGSCkGvqaCwCVbYoGyx%2Fqit%2FjUUVIDB2FuJqMma3fWeP06eq7bhUnWWDaKTHxf2cgKHRDNz5G5mrVPxCyQGhEuZXb8gI7a0VVFjK3JzNCr53i6nCh4EQrwsFSeKOlI1VIWa6opGJqtzJX9BaLPSJ22lGZSaWBb2csB8pjG%2Bp%2BczzX7GhrEWWomV2TKPLJcPGgEYg%3D%3D"" 
                       target="_blank" rel="noopener noreferrer sponsored" class="btn btn-warning fw-semibold">
                        Ver oferta en Mercado Libre ↗
                    </a>
                </div>
            </div>
        </div>

        <!-- Tarjeta Destacada 2 -->
        <div class="col">
            <div class="card h-100 shadow-sm card-destacada">
                <div class="card-header bg-white d-flex justify-content-between align-items-center">
                    <span class="badge bg-warning text-dark">Mercado Libre</span>
                    <span class="badge bg-danger">Top Ventas</span>
                </div>
                <div class="card-body">
                    <div class="text-center mb-3">
                        <img src="https://http2.mlstatic.com/D_NQ_NP_2X_841787-MLA44484414453_012021-F.webp" 
                             alt="Laptop Lenovo Ideapad Slim 3 IA PC Intel C3 Serie 3 304 (2026) 14" 8GB 512GB Menta Oled" class="img-producto" onerror="this.style.display='none';">
                    </div>
                    <h6 class="card-title">Laptop Lenovo Ideapad Slim 3 IA PC Intel C3 Serie 3 304 (2026) 14" 8GB 512GB Menta Oled</h6>
                    <p class="text-muted small mb-2">Vendedor verificado • Meses sin intereses</p>
                    <div class="fs-4 fw-bold text-success">Ver oferta actual</div>
                </div>
                <div class="card-footer bg-white border-top-0 d-grid">
                    <a href="https://meli.la/2R2xzi9" 
                       target="_blank" rel="noopener noreferrer sponsored" class="btn btn-warning fw-semibold">
                        Ver oferta en Mercado Libre ↗
                    </a>
                </div>
            </div>
        </div>

        <!-- Tarjeta Destacada 3 -->
        <div class="col">
            <div class="card h-100 shadow-sm card-destacada">
                <div class="card-header bg-white d-flex justify-content-between align-items-center">
                    <span class="badge bg-warning text-dark">Mercado Libre</span>
                    <span class="badge bg-danger">Oferta Flash</span>
                </div>
                <div class="card-body">
                    <div class="text-center mb-3">
                        <img src="https://http2.mlstatic.com/D_NQ_NP_2X_956327-MLU72637185693_112023-F.webp" 
                             alt="Botas Botínes Para Mujer Dama Frio Plataforma Térmico" class="img-producto" onerror="this.style.display='none';">
                    </div>
                    <h6 class="card-title">Botas Botínes Para Mujer Dama Frio Plataforma Térmico</h6>
                    <p class="text-muted small mb-2">Vendedor verificado • Descuento directo</p>
                    <div class="fs-4 fw-bold text-success">Ver oferta actual</div>
                </div>
                <div class="card-footer bg-white border-top-0 d-grid">
                    <a href="https://meli.la/14vh8M5" 
                       target="_blank" rel="noopener noreferrer sponsored" class="btn btn-warning fw-semibold">
                        Ver oferta en Mercado Libre ↗
                    </a>
                </div>
            </div>
        </div>
    </div>

    <!-- BLOQUE DE ANUNCIO 2 (ADSTERRA BANNER INFERIOR) -->
    <div class="ad-container mt-5">
        <span class="ad-label">Publicidad</span>
        <div class="w-100 text-center">
            <script async fetchpriority="high" data-cfasync="false" src="https://bauval.org/21/08b99aac482d758965cf337c42399e65"></script>
<div id="container-08b99aac482d758965cf337c42399e65"></div>
        </div>
    </div>
</div>

<!-- PIE DE PÁGINA CON AVISO LEGAL DE AFILIADOS Y DESCARGO DE PRECIOS -->
<footer class="bg-white border-top mt-4 py-4">
    <div class="container text-center text-muted small">
        <p class="mb-1 fw-semibold text-dark">Comparador de Precios MX</p>
        <p class="mb-2">
            <strong>Aviso de Afiliados y Publicidad:</strong> Este sitio participa en programas de marketing de afiliados (incluyendo el Programa de Afiliados de Mercado Libre) y muestra anuncios publicitarios de terceros. 
            Si realizas una compra a través de nuestros enlaces de afiliado, podemos recibir una comisión sin ningún costo adicional para ti.
        </p>
        <p class="mb-0">
            Los precios, disponibilidad y promociones mostrados son informativos y pueden variar en tiempo real dentro de cada tienda oficial.
        </p>
    </div>
</footer>

<!-- Script de filtrado/autocompletado instantáneo mientras el usuario escribe -->
<script>
    const inputBusqueda = document.getElementById('inputBusqueda');
    const listaSugerencias = document.getElementById('listaSugerencias');
    const formBuscador = document.getElementById('formBuscador');
    const urlSugerencias = '${pageContext.request.contextPath}/sugerencias';
    let debounceTimer;
    let indiceActivo = -1;

    function mostrarSugerencias(texto, data) {
        listaSugerencias.innerHTML = '';
        indiceActivo = -1;

        if (!data || data.length === 0) {
            listaSugerencias.style.display = 'none';
            return;
        }

        const palabras = texto.split(/\s+/).filter(p => p.length > 0)
            .map(p => p.replace(/[\.\*\+\?\^\$\{\}\(\)\|\[\]\\]/g, '\\$&'));
        const regex = palabras.length > 0 ? new RegExp('(' + palabras.join('|') + ')', 'gi') : null;

        data.forEach(sugerencia => {
            const item = document.createElement('button');
            item.type = 'button';
            item.className = 'list-group-item list-group-item-action d-flex justify-content-between align-items-center text-start';

            const textoResaltado = regex
                ? sugerencia.replace(regex, '<strong>$1</strong>')
                : sugerencia;

            item.innerHTML = '<span class="text-truncate me-2">🔍 ' + textoResaltado + '</span><small class="text-muted flex-shrink-0">Comparar ↵</small>';
            item.addEventListener('click', () => {
                inputBusqueda.value = sugerencia;
                listaSugerencias.style.display = 'none';
                formBuscador.submit();
            });

            listaSugerencias.appendChild(item);
        });

        listaSugerencias.style.display = 'block';
    }

    inputBusqueda.addEventListener('input', function () {
        const texto = this.value.trim();
        clearTimeout(debounceTimer);

        if (texto.length < 2) {
            listaSugerencias.style.display = 'none';
            listaSugerencias.innerHTML = '';
            return;
        }

        debounceTimer = setTimeout(() => {
            fetch(urlSugerencias + '?q=' + encodeURIComponent(texto))
                .then(res => {
                    if (!res.ok) throw new Error('HTTP ' + res.status);
                    return res.json();
                })
                .then(data => mostrarSugerencias(texto, data))
                .catch(err => {
                    console.error('Error cargando sugerencias:', err);
                    listaSugerencias.style.display = 'none';
                });
        }, 250);
    });

    // Navegación con flechas arriba/abajo y Escape
    inputBusqueda.addEventListener('keydown', function (e) {
        const items = listaSugerencias.querySelectorAll('.list-group-item');
        if (items.length === 0 || listaSugerencias.style.display === 'none') return;

        if (e.key === 'ArrowDown') {
            e.preventDefault();
            indiceActivo = (indiceActivo + 1) % items.length;
            actualizarSeleccion(items);
        } else if (e.key === 'ArrowUp') {
            e.preventDefault();
            indiceActivo = (indiceActivo - 1 + items.length) % items.length;
            actualizarSeleccion(items);
        } else if (e.key === 'Enter' && indiceActivo >= 0) {
            e.preventDefault();
            items[indiceActivo].click();
        } else if (e.key === 'Escape') {
            listaSugerencias.style.display = 'none';
        }
    });

    function actualizarSeleccion(items) {
        items.forEach((el, idx) => {
            if (idx === indiceActivo) {
                el.classList.add('active');
                inputBusqueda.value = el.querySelector('span').innerText.replace('🔍 ', '').trim();
            } else {
                el.classList.remove('active');
            }
        });
    }

    document.addEventListener('click', function (e) {
        if (!e.target.closest('.search-wrapper')) {
            listaSugerencias.style.display = 'none';
        }
    });
</script>

</body>
</html>
