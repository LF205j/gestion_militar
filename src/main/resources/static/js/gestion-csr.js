/**
 * Cliente CSR (Client-Side Rendering) para Gestión Militar.
 * Consume los endpoints REST JSON (/api/*) vía fetch(), permitiendo inspeccionar
 * todas las respuestas JSON reales en DevTools -> Network -> Fetch/XHR.
 */
(function (window) {
    'use strict';

    if (window.GestionCSR) {
        return;
    }

    function escapeHtml(value) {
        if (value === null || value === undefined) return '';
        return String(value)
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;')
            .replace(/'/g, '&#39;');
    }

    async function apiFetch(url, options = {}) {
        const headers = Object.assign(
            { 'Accept': 'application/json' },
            options.body ? { 'Content-Type': 'application/json' } : {},
            options.headers || {}
        );

        const response = await fetch(url, Object.assign(
            { credentials: 'same-origin' },
            options,
            { headers }
        ));

        if (response.status === 401) {
            window.location.href = '/login';
            throw { status: 401, mensaje: 'Sesión expirada o no autenticada.' };
        }

        const text = await response.text();
        let data = null;
        try {
            data = text ? JSON.parse(text) : null;
        } catch (e) {
            data = { mensaje: text };
        }

        if (!response.ok) {
            const mensaje = (data && (data.mensaje || data.error || data.message))
                || `Error HTTP ${response.status}`;
            throw { status: response.status, mensaje, data };
        }

        return data;
    }

    function obtenerOCrearContenedorAlertas(containerId = 'alertas-csr', referenciaForm = null) {
        let container = document.getElementById(containerId);
        if (!container) {
            container = document.createElement('div');
            container.id = containerId;
            if (referenciaForm && referenciaForm.parentNode) {
                referenciaForm.parentNode.insertBefore(container, referenciaForm);
            } else {
                const cuerpo = document.querySelector('.cuerpo-formulario') || document.querySelector('main');
                if (cuerpo) cuerpo.prepend(container);
            }
        }
        return container;
    }

    function mostrarAlerta(tipo, mensaje, containerId = 'alertas-csr', referenciaForm = null, opciones = null) {
        const container = obtenerOCrearContenedorAlertas(containerId, referenciaForm);
        if (!container) return;

        if (!mensaje) {
            container.innerHTML = '';
            return;
        }

        const esExito = tipo === 'success';
        const clase = esExito ? 'alert-success' : 'alert-danger';
        const icono = esExito ? 'fa-circle-check text-success' : 'fa-triangle-exclamation text-danger';

        let extraHtml = '';
        if (opciones && opciones.volverUrl) {
            extraHtml += `
                <div class="mt-2">
                    <a href="${escapeHtml(opciones.volverUrl)}" class="btn btn-sm btn-outline-success fw-semibold">
                        <i class="fa-solid fa-arrow-left me-1"></i>Volver al listado
                    </a>
                </div>
            `;
        }

        container.innerHTML = `
            <div class="alert ${clase} mb-4 shadow-sm rounded-3 py-2 px-3" role="alert">
                <div class="d-flex align-items-center justify-content-between gap-2">
                    <div class="d-flex align-items-center gap-2">
                        <i class="fa-solid ${icono} fs-5"></i>
                        <span class="small fw-semibold">${escapeHtml(mensaje)}</span>
                    </div>
                    <button type="button" class="btn-close btn-sm" aria-label="Cerrar" onclick="this.closest('.alert').remove()"></button>
                </div>
                ${extraHtml}
            </div>
        `;
        container.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
    }

    function consumirFlashPendiente(containerId = 'alertas-csr') {
        try {
            const raw = sessionStorage.getItem('gm_flash');
            if (!raw) return;
            sessionStorage.removeItem('gm_flash');
            const flash = JSON.parse(raw);
            if (flash && flash.mensaje) {
                mostrarAlerta(flash.tipo || 'success', flash.mensaje, containerId);
            }
        } catch (_) {
            // ignorar
        }
    }

    function guardarFlashYRedirigir(tipo, mensaje, destinoUrl) {
        try {
            sessionStorage.setItem('gm_flash', JSON.stringify({ tipo, mensaje }));
        } catch (_) {
            // ignorar
        }
        window.location.href = destinoUrl;
    }

    function renderBadgeEstado(estado) {
        if (estado === false) {
            return `<span class="badge-estado-inactivo"><i class="fa-solid fa-circle-xmark"></i> Inactivo (0)</span>`;
        }
        return `<span class="badge-estado-activo"><i class="fa-solid fa-circle-check"></i> Activo (1)</span>`;
    }

    function renderAccionesEstado({ id, estado, soloLectura, editarUrl, eliminarUrl, permitirBaja = true }) {
        if (soloLectura) {
            return `
                <span class="badge" style="background: rgba(100, 116, 139, 0.12); color: #475569; border: 1px solid rgba(100, 116, 139, 0.25); font-weight: 600; font-size: 0.8rem; padding: 5px 8px;">
                    <i class="fa-solid fa-lock me-1"></i>Solo lectura
                </span>
            `;
        }

        let html = `
            <a href="${escapeHtml(editarUrl)}" class="btn-accion-tabla me-1" title="Editar registro">
                <i class="fa-solid fa-pen" style="font-size: 0.9rem;"></i>
            </a>
        `;

        if (permitirBaja) {
            if (estado === false) {
                html += `
                    <button type="button" class="btn-accion-tabla restore border-0 bg-transparent js-reactivar" data-id="${id}" title="Reactivar registro (Alta lógica)">
                        <i class="fa-solid fa-rotate-left" style="font-size: 0.95rem;"></i>
                    </button>
                `;
            } else {
                html += `
                    <a href="${escapeHtml(eliminarUrl)}" class="btn-accion-tabla delete" title="Dar de baja lógica">
                        <i class="fa-solid fa-trash" style="font-size: 0.9rem;"></i>
                    </a>
                `;
            }
        }
        return html;
    }

    function renderFilaVacia(colspan, mensaje) {
        return `
            <tr>
                <td colspan="${colspan}" class="text-center py-5 text-muted">
                    <i class="fa-solid fa-inbox fa-2x mb-2 text-secondary d-block" style="opacity: 0.5;"></i>
                    <span>${escapeHtml(mensaje)}</span>
                </td>
            </tr>
        `;
    }

    function renderPaginacion(container, pageData, onPageChange) {
        if (!container) return;
        const meta = pageData.page || pageData;
        const content = pageData.content || [];
        const totalElements = meta.totalElements ?? content.length;
        const totalPages = meta.totalPages ?? 1;
        const number = meta.number ?? 0;
        const size = meta.size ?? 10;

        if (!totalElements || totalElements <= 0) {
            container.innerHTML = '';
            return;
        }

        const desde = (number * size) + 1;
        const hasta = (number * size) + content.length;
        const esPrimera = number <= 0;
        const esUltima = number >= totalPages - 1;

        let paginasHtml = '';
        if (totalPages > 1) {
            const start = Math.max(0, number - 2);
            const end = Math.min(totalPages - 1, number + 2);
            let botonesNum = '';
            for (let i = start; i <= end; i++) {
                botonesNum += `
                    <li class="page-item ${i === number ? 'active' : ''}">
                        <button type="button" class="page-link rounded-2 px-2" data-page="${i}">${i + 1}</button>
                    </li>
                `;
            }

            paginasHtml = `
                <nav aria-label="Navegación de páginas">
                    <ul class="pagination pagination-sm mb-0 gap-1 align-items-center">
                        <li class="page-item ${esPrimera ? 'disabled' : ''}">
                            <button type="button" class="page-link rounded-2" data-page="0" title="Primera página">
                                <i class="fa-solid fa-angles-left small"></i>
                            </button>
                        </li>
                        <li class="page-item ${esPrimera ? 'disabled' : ''}">
                            <button type="button" class="page-link rounded-2" data-page="${Math.max(0, number - 1)}">
                                <i class="fa-solid fa-chevron-left me-1 small"></i> Anterior
                            </button>
                        </li>
                        ${botonesNum}
                        <li class="page-item ${esUltima ? 'disabled' : ''}">
                            <button type="button" class="page-link rounded-2" data-page="${Math.min(totalPages - 1, number + 1)}">
                                Siguiente <i class="fa-solid fa-chevron-right ms-1 small"></i>
                            </button>
                        </li>
                        <li class="page-item ${esUltima ? 'disabled' : ''}">
                            <button type="button" class="page-link rounded-2" data-page="${totalPages - 1}" title="Última página">
                                <i class="fa-solid fa-angles-right small"></i>
                            </button>
                        </li>
                    </ul>
                </nav>
            `;
        }

        container.innerHTML = `
            <div class="paginacion-saas-container d-flex justify-content-between align-items-center flex-wrap gap-3">
                <div class="text-secondary small d-flex align-items-center gap-1">
                    <span>Mostrando</span>
                    <span class="fw-bold text-dark">${desde}</span>
                    <span>a</span>
                    <span class="fw-bold text-dark">${hasta}</span>
                    <span>de</span>
                    <span class="fw-bold text-dark">${totalElements}</span>
                    <span>registros</span>
                    <span class="badge bg-secondary-subtle text-secondary ms-2">Pág. ${number + 1} de ${totalPages}</span>
                </div>
                ${paginasHtml}
            </div>
        `;

        container.querySelectorAll('button[data-page]').forEach(btn => {
            btn.addEventListener('click', () => {
                if (btn.closest('.page-item')?.classList.contains('disabled')) return;
                onPageChange(parseInt(btn.dataset.page, 10));
            });
        });
    }

    function initTablaCrud({
        apiEndpoint,
        tbodyId = 'tabla-body-csr',
        paginacionId = 'paginacion-csr',
        formFiltrosId = 'form-filtros-csr',
        btnLimpiarId = 'btn-limpiar-csr',
        colspan = 5,
        emptyMessage = 'No se encontraron registros.',
        renderRow,
        onDataLoaded
    }) {
        const tbody = document.getElementById(tbodyId);
        const paginacionEl = document.getElementById(paginacionId);
        const formFiltros = document.getElementById(formFiltrosId);
        const btnLimpiar = document.getElementById(btnLimpiarId);

        const paramsIniciales = new URLSearchParams(window.location.search);
        const state = {
            page: parseInt(paramsIniciales.get('page') || '0', 10) || 0,
            estado: paramsIniciales.get('estado') || '',
            sortBy: paramsIniciales.get('sortBy') || 'id',
            sortDir: paramsIniciales.get('sortDir') || 'asc'
        };

        if (formFiltros) {
            const selEstado = formFiltros.querySelector('[name="estado"]');
            const selSortBy = formFiltros.querySelector('[name="sortBy"]');
            const selSortDir = formFiltros.querySelector('[name="sortDir"]');
            if (selEstado) selEstado.value = state.estado;
            if (selSortBy && state.sortBy) selSortBy.value = state.sortBy;
            if (selSortDir && state.sortDir) selSortDir.value = state.sortDir;
        }

        async function cargarDatos() {
            if (tbody) {
                tbody.innerHTML = `
                    <tr>
                        <td colspan="${colspan}" class="text-center py-5 text-muted">
                            <div class="spinner-border spinner-border-sm text-primary me-2" role="status"></div>
                            Cargando registros...
                        </td>
                    </tr>
                `;
            }

            const query = new URLSearchParams();
            query.set('page', String(state.page));
            query.set('size', '10');
            if (state.estado !== '') query.set('estado', state.estado);
            if (state.sortBy) query.set('sortBy', state.sortBy);
            if (state.sortDir) query.set('sortDir', state.sortDir);

            try {
                const pageData = await apiFetch(`${apiEndpoint}?${query.toString()}`);
                const items = pageData.content || [];

                if (tbody) {
                    if (items.length === 0) {
                        tbody.innerHTML = renderFilaVacia(colspan, emptyMessage);
                    } else {
                        tbody.innerHTML = items.map(renderRow).join('');
                        tbody.querySelectorAll('.js-reactivar').forEach(btn => {
                            btn.addEventListener('click', async () => {
                                const id = btn.dataset.id;
                                const endpoint = `${apiEndpoint}/${id}/reactivar`;
                                try {
                                    const reactivado = await apiFetch(endpoint, { method: 'PATCH' });
                                    mostrarAlerta(
                                        'success',
                                        `Registro #${id} reactivado con éxito (Alta lógica).`,
                                        'alertas-csr',
                                        null,
                                        { metodo: 'PATCH', endpoint, jsonData: reactivado }
                                    );
                                    cargarDatos();
                                } catch (err) {
                                    mostrarAlerta('danger', err.mensaje, 'alertas-csr', null,
                                        err.data ? { metodo: 'PATCH', endpoint, jsonData: err.data } : null);
                                }
                            });
                        });
                    }
                }

                renderPaginacion(paginacionEl, pageData, (nuevaPagina) => {
                    state.page = nuevaPagina;
                    cargarDatos();
                });

                if (typeof onDataLoaded === 'function') {
                    onDataLoaded(pageData);
                }

                if (typeof lucide !== 'undefined') {
                    lucide.createIcons();
                }
            } catch (err) {
                mostrarAlerta('danger', err.mensaje);
                if (tbody) {
                    tbody.innerHTML = renderFilaVacia(colspan, err.mensaje);
                }
            }
        }

        if (formFiltros) {
            formFiltros.addEventListener('submit', (e) => {
                e.preventDefault();
                state.page = 0;
                state.estado = formFiltros.querySelector('[name="estado"]')?.value ?? '';
                state.sortBy = formFiltros.querySelector('[name="sortBy"]')?.value ?? 'id';
                state.sortDir = formFiltros.querySelector('[name="sortDir"]')?.value ?? 'asc';
                cargarDatos();
            });
        }

        if (btnLimpiar) {
            btnLimpiar.addEventListener('click', (e) => {
                e.preventDefault();
                state.page = 0;
                state.estado = '';
                state.sortBy = 'id';
                state.sortDir = 'asc';
                if (formFiltros) {
                    const selEstado = formFiltros.querySelector('[name="estado"]');
                    const selSortBy = formFiltros.querySelector('[name="sortBy"]');
                    const selSortDir = formFiltros.querySelector('[name="sortDir"]');
                    if (selEstado) selEstado.value = '';
                    if (selSortBy) selSortBy.value = 'id';
                    if (selSortDir) selSortDir.value = 'asc';
                }
                cargarDatos();
            });
        }

        consumirFlashPendiente();
        cargarDatos();

        return { recargar: cargarDatos, state };
    }

    function initHome(usuarioId) {
        const perfilContainer = document.getElementById('home-perfil-csr');
        const serviciosContainer = document.getElementById('home-servicios-csr');
        const url = usuarioId ? `/api/perfil/${usuarioId}` : '/api/perfil';

        async function cargarHome() {
            try {
                const data = await apiFetch(url);
                const u = data.usuario;
                const servicios = data.servicios || [];

                if (perfilContainer) {
                    if (!u) {
                        perfilContainer.innerHTML = `
                            <div class="profile-card" style="padding: 40px; text-align: center;">
                                <h2><i data-lucide="alert-triangle" style="color: #e74c3c;"></i> Ficha no encontrada</h2>
                                <p>No se pudieron cargar los datos del personal militar. Por favor, vuelve a iniciar sesión.</p>
                            </div>
                        `;
                    } else {
                        perfilContainer.innerHTML = `
                            <div class="profile-card">
                                <div class="profile-header">
                                    <div class="profile-avatar">
                                        <i data-lucide="user"></i>
                                    </div>
                                    <div class="profile-title">
                                        <h1>${escapeHtml((u.nombre || '') + ' ' + (u.apellido || ''))}</h1>
                                        <span class="badge-rank">${escapeHtml(u.tipoUsuario || 'SIN ROL')}</span>
                                    </div>
                                </div>

                                <div class="profile-body">
                                    <div class="info-box">
                                        <h3><i data-lucide="mail"></i> Correo Electrónico</h3>
                                        <p>${escapeHtml(u.email || '-')}</p>
                                    </div>

                                    <div class="info-box destacado">
                                        <h3><i data-lucide="shield-half"></i> Cuerpo Militar</h3>
                                        <p>${escapeHtml(u.nombreCuerpo || 'Sin asignar')}</p>
                                    </div>

                                    <div class="info-box">
                                        <h3><i data-lucide="home"></i> Cuartel Asignado</h3>
                                        <p>${escapeHtml(u.nombreCuartel || 'Sin asignar')}</p>
                                    </div>

                                    <div class="info-box">
                                        <h3><i data-lucide="users"></i> Compañía</h3>
                                        <p>${escapeHtml(u.nombreCompania || 'Sin asignar')}</p>
                                    </div>
                                </div>
                            </div>
                        `;
                    }
                }

                if (serviciosContainer) {
                    if (servicios.length === 0) {
                        serviciosContainer.innerHTML = `
                            <p style="text-align: center; color: #7f8c8d; margin: 20px 0;">
                                <i data-lucide="info" style="vertical-align: middle; margin-right: 5px;"></i>
                                Este usuario no tiene servicios asignados actualmente.
                            </p>
                        `;
                    } else {
                        const filas = servicios.map(rs => {
                            const estadoHtml = rs.realizado
                                ? `<span style="background: #27ae60; color: white; padding: 4px 10px; border-radius: 12px; font-size: 0.85rem;">Realizado</span>`
                                : `
                                    <div style="display: flex; flex-direction: column; align-items: flex-end; gap: 5px;">
                                        <span style="background: #f1c40f; color: #2c3e50; padding: 4px 10px; border-radius: 12px; font-size: 0.85rem;">Pendiente</span>
                                        <button type="button" class="js-completar-servicio" data-id="${rs.idRealizaServicio}"
                                            style="background: #3498db; color: white; border: none; padding: 4px 8px; border-radius: 4px; cursor: pointer; font-size: 0.75rem; display: flex; align-items: center; gap: 4px;">
                                            <i data-lucide="check-circle" style="width: 12px; height: 12px;"></i>
                                            Completar
                                        </button>
                                    </div>
                                `;

                            return `
                                <tr style="border-bottom: 1px solid #eee; transition: background 0.2s;"
                                    onmouseover="this.style.backgroundColor='#f9f9f9'"
                                    onmouseout="this.style.backgroundColor='transparent'">
                                    <td style="padding: 12px; color: #34495e; font-weight: 500;">${escapeHtml(rs.nombreServicio)}</td>
                                    <td style="padding: 12px; color: #7f8c8d;">${escapeHtml(rs.fecha || '')}</td>
                                    <td style="padding: 12px; text-align: right;">${estadoHtml}</td>
                                </tr>
                            `;
                        }).join('');

                        serviciosContainer.innerHTML = `
                            <table style="width: 100%; border-collapse: collapse;">
                                <thead>
                                    <tr style="text-align: left; border-bottom: 2px solid #ecf0f1;">
                                        <th style="padding: 12px; color: #2c3e50;">Nombre del Servicio</th>
                                        <th style="padding: 12px; color: #2c3e50;">Fecha</th>
                                        <th style="padding: 12px; color: #2c3e50; text-align: right;">Estado / Acción</th>
                                    </tr>
                                </thead>
                                <tbody>${filas}</tbody>
                            </table>
                        `;

                        serviciosContainer.querySelectorAll('.js-completar-servicio').forEach(btn => {
                            btn.addEventListener('click', async () => {
                                const idServ = btn.dataset.id;
                                const endpoint = `/api/perfil/servicios/${idServ}/completar`;
                                try {
                                    const resultado = await apiFetch(endpoint, { method: 'PATCH' });
                                    mostrarAlerta(
                                        'success',
                                        `Servicio #${idServ} marcado como realizado.`,
                                        'alertas-csr',
                                        null,
                                        { metodo: 'PATCH', endpoint, jsonData: resultado }
                                    );
                                    cargarHome();
                                } catch (err) {
                                    mostrarAlerta('danger', err.mensaje, 'alertas-csr', null,
                                        err.data ? { metodo: 'PATCH', endpoint, jsonData: err.data } : null);
                                }
                            });
                        });
                    }
                }

                if (typeof lucide !== 'undefined') {
                    lucide.createIcons();
                }
            } catch (err) {
                if (perfilContainer) {
                    perfilContainer.innerHTML = `
                        <div class="profile-card" style="padding: 40px; text-align: center;">
                            <h2 style="color: #e74c3c;"><i data-lucide="shield-alert"></i> ${escapeHtml(err.status || 'Error')}</h2>
                            <p style="color: #334155;">${escapeHtml(err.mensaje)}</p>
                            <a href="/api/home" style="display:inline-block; margin-top:12px; padding:8px 16px; background:#1d4ed8; color:#fff; border-radius:6px; text-decoration:none;">Volver a mi perfil</a>
                        </div>
                    `;
                    if (typeof lucide !== 'undefined') lucide.createIcons();
                }
            }
        }

        cargarHome();
    }

    /**
     * Intercepta automáticamente los formularios de Agregar, Editar, Eliminar y Asignar
     * para enviar y recibir JSON contra /api/* (visible en DevTools -> Network -> Fetch/XHR).
     */
    function autoWireFormsJson() {
        const mapaRecursos = {
            cuartel: { api: '/api/cuarteles', consultar: '/api/cuartel/consultar', nombre: 'Cuartel' },
            compania: { api: '/api/companias', consultar: '/api/compania/consultar', nombre: 'Compañía' },
            cuerpo: { api: '/api/cuerpos', consultar: '/api/cuerpo/consultar', nombre: 'Cuerpo' },
            servicio: { api: '/api/servicios', consultar: '/api/servicio/consultar', nombre: 'Servicio' },
            usuario: { api: '/api/usuarios', consultar: '/api/usuario/consultar', nombre: 'Usuario' },
            rol: { api: '/api/roles', consultar: '/api/rol/consultar', nombre: 'Rol' }
        };

        function construirPayload(recurso, fd, form) {
            const val = (k) => {
                const v = fd.get(k);
                return v !== null ? String(v).trim() : null;
            };
            const num = (k) => {
                const v = val(k);
                return v ? Number(v) : null;
            };

            switch (recurso) {
                case 'cuartel':
                    return { nombreCuartel: val('nombreCuartel'), ubicacion: val('ubicacion') };
                case 'compania':
                    return { actividadPrincipal: val('actividadPrincipal'), cuartelId: num('cuartelId') };
                case 'cuerpo':
                    return { denominacionCuerpo: val('denominacionCuerpo') };
                case 'servicio':
                    return {
                        nombreServicio: val('nombre_servicio') || val('nombreServicio'),
                        descripcionServicio: val('descripcion_servicio') || val('descripcionServicio'),
                        rango: num('rango')
                    };
                case 'usuario': {
                    const pass = val('nuevaPass') || val('contrasenia');
                    return {
                        nombre: val('nombre'),
                        apellido: val('apellido'),
                        email: val('email'),
                        contrasenia: pass && pass.length > 0 ? pass : null,
                        tipoUsuario: val('tipoUsuario'),
                        idCuartel: num('idCuartel'),
                        idCuerpo: num('idCuerpo'),
                        idCompania: num('idCompania')
                    };
                }
                case 'rol': {
                    const idsPermisos = Array.from(form.querySelectorAll('input[name="idsPermisos"]:checked'))
                        .map(cb => Number(cb.value));
                    return {
                        nombre: val('nombre'),
                        nivelJerarquia: num('nivelJerarquia'),
                        idsPermisos
                    };
                }
                default:
                    return {};
            }
        }

        document.querySelectorAll('form[method="post"], form[method="POST"]').forEach(form => {
            const actionAttr = form.getAttribute('action') || '';
            let pathname = actionAttr;
            try {
                pathname = new URL(actionAttr, window.location.origin).pathname;
            } catch (_) {
                // usar tal cual
            }

            // 1. CRUD estándar: /api/{recurso}/{agregar|editar|eliminar}
            const matchCrud = pathname.match(/^\/api\/(cuartel|compania|cuerpo|servicio|usuario|rol)\/(agregar|editar|eliminar)$/);
            if (matchCrud) {
                const recurso = matchCrud[1];
                const operacion = matchCrud[2];
                const cfg = mapaRecursos[recurso];

                form.addEventListener('submit', async (e) => {
                    e.preventDefault();
                    const fd = new FormData(form);

                    try {
                        if (operacion === 'agregar') {
                            const payload = construirPayload(recurso, fd, form);
                            const creado = await apiFetch(cfg.api, {
                                method: 'POST',
                                body: JSON.stringify(payload)
                            });
                            form.reset();
                            mostrarAlerta(
                                'success',
                                `${cfg.nombre} registrado con éxito (ID: #${creado?.id ?? ''}).`,
                                'alertas-csr',
                                form,
                                {
                                    metodo: 'POST',
                                    endpoint: cfg.api,
                                    jsonData: creado,
                                    volverUrl: cfg.consultar
                                }
                            );
                        } else if (operacion === 'editar') {
                            const id = fd.get('id');
                            const endpoint = `${cfg.api}/${id}`;
                            const payload = construirPayload(recurso, fd, form);
                            const actualizado = await apiFetch(endpoint, {
                                method: 'PUT',
                                body: JSON.stringify(payload)
                            });
                            const passInput = form.querySelector('input[name="nuevaPass"]');
                            if (passInput) passInput.value = '';
                            mostrarAlerta(
                                'success',
                                `${cfg.nombre} #${id} actualizado con éxito.`,
                                'alertas-csr',
                                form,
                                {
                                    metodo: 'PUT',
                                    endpoint,
                                    jsonData: actualizado,
                                    volverUrl: cfg.consultar
                                }
                            );
                        } else if (operacion === 'eliminar') {
                            const id = fd.get('id');
                            const endpoint = `${cfg.api}/${id}`;
                            const eliminado = await apiFetch(endpoint, { method: 'DELETE' });
                            const btnSubmit = form.querySelector('button[type="submit"]');
                            if (btnSubmit) btnSubmit.disabled = true;
                            mostrarAlerta(
                                'success',
                                `${cfg.nombre} #${id} dado de baja con éxito (Baja lógica).`,
                                'alertas-csr',
                                form,
                                {
                                    metodo: 'DELETE',
                                    endpoint,
                                    jsonData: eliminado,
                                    volverUrl: cfg.consultar
                                }
                            );
                        }
                    } catch (err) {
                        const metodoErr = operacion === 'agregar' ? 'POST' : (operacion === 'editar' ? 'PUT' : 'DELETE');
                        const endpointErr = operacion === 'agregar' ? cfg.api : `${cfg.api}/${fd.get('id') ?? ''}`;
                        mostrarAlerta('danger', err.mensaje, 'alertas-csr', form,
                            err.data ? { metodo: metodoErr, endpoint: endpointErr, jsonData: err.data } : null);
                    }
                });
                return;
            }

            // 2. Asignaciones: /api/asignacion/asignar/{cuartel|compania|cuerpo|servicio}
            const matchAsig = pathname.match(/^\/api\/asignacion\/asignar\/(cuartel|compania|cuerpo|servicio)$/);
            if (matchAsig) {
                const tipo = matchAsig[1];
                form.addEventListener('submit', async (e) => {
                    e.preventDefault();
                    const fd = new FormData(form);
                    const idUsuario = Number(fd.get('usuarioId') || fd.get('idUsuario'));

                    let payload;
                    if (tipo === 'cuartel') {
                        payload = { idUsuario, idCuartel: Number(fd.get('idCuartel')) };
                    } else if (tipo === 'compania') {
                        payload = { idUsuario, idCompania: Number(fd.get('idCompania')) };
                    } else if (tipo === 'cuerpo') {
                        payload = { idUsuario, idCuerpo: Number(fd.get('idCuerpo')) };
                    } else {
                        const hoy = new Date().toISOString().slice(0, 10);
                        payload = {
                            idUsuario,
                            idServicio: Number(fd.get('idServicio')),
                            fechaRealizacion: fd.get('fechaRealizacion') || hoy,
                            observaciones: fd.get('observaciones') || null
                        };
                    }

                    const endpoint = `/api/asignaciones/${tipo}`;
                    try {
                        const resultado = await apiFetch(endpoint, {
                            method: 'POST',
                            body: JSON.stringify(payload)
                        });
                        mostrarAlerta(
                            'success',
                            `Asignación de ${tipo} completada con éxito para el usuario #${idUsuario}.`,
                            'alertas-csr',
                            form,
                            {
                                metodo: 'POST',
                                endpoint,
                                jsonData: resultado,
                                volverUrl: '/api/asignacion/consultar'
                            }
                        );
                        form.reset();
                    } catch (err) {
                        mostrarAlerta('danger', err.mensaje, 'alertas-csr', form,
                            err.data ? { metodo: 'POST', endpoint, jsonData: err.data } : null);
                    }
                });
                return;
            }

            // 3. Reasignación masiva: /api/asignacion/reasignar
            if (pathname === '/api/asignacion/reasignar') {
                form.addEventListener('submit', async (e) => {
                    e.preventDefault();
                    const fd = new FormData(form);
                    const idDestino = fd.get('idDestino');
                    let tipo = null;
                    let idOrigen = null;

                    if (fd.get('idCuartel')) { tipo = 'cuartel'; idOrigen = fd.get('idCuartel'); }
                    else if (fd.get('idCompania')) { tipo = 'compania'; idOrigen = fd.get('idCompania'); }
                    else if (fd.get('idCuerpo')) { tipo = 'cuerpo'; idOrigen = fd.get('idCuerpo'); }

                    if (!tipo || !idOrigen || !idDestino) {
                        mostrarAlerta('danger', 'Debe completar el ID de origen y el ID de destino.', 'alertas-csr', form);
                        return;
                    }

                    const endpoint = `/api/asignaciones/reasignar/${tipo}?idOrigen=${encodeURIComponent(idOrigen)}&idDestino=${encodeURIComponent(idDestino)}`;
                    try {
                        const trasladados = await apiFetch(endpoint, { method: 'PATCH' });
                        const cantidad = Array.isArray(trasladados) ? trasladados.length : 0;
                        mostrarAlerta(
                            'success',
                            `¡Traslado masivo exitoso! ${cantidad} efectivo(s) reasignado(s) de ${tipo} #${idOrigen} a #${idDestino}.`,
                            'alertas-csr',
                            form,
                            {
                                metodo: 'PATCH',
                                endpoint,
                                jsonData: trasladados,
                                volverUrl: '/api/asignacion/consultar'
                            }
                        );
                        form.reset();
                    } catch (err) {
                        mostrarAlerta('danger', err.mensaje, 'alertas-csr', form,
                            err.data ? { metodo: 'PATCH', endpoint, jsonData: err.data } : null);
                    }
                });
            }
        });
    }

    document.addEventListener('DOMContentLoaded', autoWireFormsJson);

    window.GestionCSR = {
        escapeHtml,
        apiFetch,
        mostrarAlerta,
        consumirFlashPendiente,
        guardarFlashYRedirigir,
        renderBadgeEstado,
        renderAccionesEstado,
        renderFilaVacia,
        renderPaginacion,
        initTablaCrud,
        initHome
    };
})(window);
