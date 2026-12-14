package com.defensa.gestion_militar.Exceptions;

import com.defensa.gestion_militar.Controllers.WebViewController;
import com.defensa.gestion_militar.Services.NavbarService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.FlashMap;
import org.springframework.web.servlet.FlashMapManager;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.support.RequestContextUtils;

import java.net.URI;

@ControllerAdvice(assignableTypes = WebViewController.class)
@Order(Ordered.LOWEST_PRECEDENCE)
public class WebExceptionHandler {

    @Autowired
    private NavbarService navbarService;

    @ExceptionHandler(CredencialInvalidaException.class)
    public ModelAndView handleCredencialInvalida(
            CredencialInvalidaException ex,
            HttpServletRequest request,
            HttpServletResponse response) {
        ModelAndView mv = new ModelAndView("login");
        mv.setStatus(HttpStatus.UNAUTHORIZED);
        mv.addObject("error", ex.getMessage() != null ? ex.getMessage() : "Credenciales incorrectas.");
        return mv;
    }

    @ExceptionHandler(AccesoDenegadoException.class)
    public ModelAndView handleAccesoDenegado(
            AccesoDenegadoException ex,
            HttpServletRequest request,
            HttpServletResponse response) {
        return resolverRespuestaWeb(HttpStatus.FORBIDDEN, "Acceso Denegado", ex.getMessage(), request, response);
    }

    @ExceptionHandler(RecursosNoEncontradoException.class)
    public ModelAndView handleRecursoNoEncontrado(
            RecursosNoEncontradoException ex,
            HttpServletRequest request,
            HttpServletResponse response) {
        return resolverRespuestaWeb(HttpStatus.NOT_FOUND, "Recurso No Encontrado", ex.getMessage(), request, response);
    }

    @ExceptionHandler(ReglaNegocioException.class)
    public ModelAndView handleReglaNegocio(
            ReglaNegocioException ex,
            HttpServletRequest request,
            HttpServletResponse response) {
        return resolverRespuestaWeb(HttpStatus.BAD_REQUEST, "Operación No Permitida", ex.getMessage(), request,
                response);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ModelAndView handleIllegalArgument(
            IllegalArgumentException ex,
            HttpServletRequest request,
            HttpServletResponse response) {
        return resolverRespuestaWeb(HttpStatus.BAD_REQUEST, "Datos Inválidos", ex.getMessage(), request, response);
    }

    @ExceptionHandler(Exception.class)
    public ModelAndView handleGenericException(
            Exception ex,
            HttpServletRequest request,
            HttpServletResponse response) {
        return construirVistaError(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Error Interno del Sistema",
                "Ocurrió un error inesperado al procesar la solicitud.",
                request);
    }

    private ModelAndView resolverRespuestaWeb(
            HttpStatus status,
            String titulo,
            String mensaje,
            HttpServletRequest request,
            HttpServletResponse response) {

        String mensajeFinal = (mensaje != null && !mensaje.isBlank()) ? mensaje : status.getReasonPhrase();

        if ("POST".equalsIgnoreCase(request.getMethod())) {
            String localReferer = extraerRutaLocal(request.getHeader("Referer"));
            if (localReferer != null) {
                guardarFlashError(request, response, localReferer, mensajeFinal);
                return new ModelAndView("redirect:" + localReferer);
            }
        }

        return construirVistaError(status, titulo, mensajeFinal, request);
    }

    private ModelAndView construirVistaError(
            HttpStatus status,
            String titulo,
            String mensaje,
            HttpServletRequest request) {
        ModelAndView mv = new ModelAndView("error");
        mv.setStatus(status);
        mv.addObject("statusCode", status.value());
        mv.addObject("tituloError", titulo);
        mv.addObject("mensajeError", mensaje);
        mv.addObject("rutaSolicitada", request.getRequestURI());
        try {
            mv.addObject("menuNavbar", navbarService.obtenerMenu());
        } catch (Exception ignored) {
            mv.addObject("menuNavbar", java.util.Collections.emptyList());
        }
        return mv;
    }

    private void guardarFlashError(
            HttpServletRequest request,
            HttpServletResponse response,
            String targetUrl,
            String mensaje) {
        FlashMap flashMap = RequestContextUtils.getOutputFlashMap(request);
        if (flashMap != null) {
            flashMap.put("error", mensaje);
            flashMap.put("mensajeError", mensaje);
            int queryIdx = targetUrl.indexOf('?');
            String targetPath = (queryIdx >= 0) ? targetUrl.substring(0, queryIdx) : targetUrl;
            flashMap.setTargetRequestPath(targetPath);

            FlashMapManager flashMapManager = RequestContextUtils.getFlashMapManager(request);
            if (flashMapManager != null) {
                flashMapManager.saveOutputFlashMap(flashMap, request, response);
            }
        }
    }

    private String extraerRutaLocal(String referer) {
        if (referer == null || referer.isBlank()) {
            return null;
        }
        try {
            URI uri = URI.create(referer);
            String path = uri.getRawPath();
            if (path == null || !path.startsWith("/")) {
                return null;
            }
            String query = uri.getRawQuery();
            return (query != null && !query.isBlank()) ? path + "?" + query : path;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
