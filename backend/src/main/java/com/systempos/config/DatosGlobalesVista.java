package com.systempos.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Datos disponibles en todas las vistas web (por ejemplo, para marcar la opción activa del menú).
 */
@ControllerAdvice(basePackages = "com.systempos.controller")
public class DatosGlobalesVista {

    @ModelAttribute("rutaActual")
    public String rutaActual(HttpServletRequest request) {
        return request.getRequestURI();
    }
}
