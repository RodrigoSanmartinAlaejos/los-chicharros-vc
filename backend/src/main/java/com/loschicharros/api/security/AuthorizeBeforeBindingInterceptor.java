package com.loschicharros.api.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.access.expression.WebExpressionAuthorizationManager;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Comprueba el {@code @PreAuthorize} de cada endpoint <em>antes</em> de leer y validar el cuerpo
 * (H28). Spring Security lo evalúa al llamar al método, cuando el cuerpo ya se ha validado: sin
 * esto, una cuenta sin permiso que manda un cuerpo incompleto recibe un 400 con los errores de
 * validación en vez de un 403, y conoce así los campos de una operación que no puede hacer. El
 * {@code @PreAuthorize} del método se sigue evaluando después; aquí solo se adelanta.
 *
 * <p>Las expresiones del proyecto son las de {@link Roles} ({@code hasRole}, {@code hasAnyRole} e
 * {@code isAuthenticated}), que valen igual en el contexto de la petición web.
 */
class AuthorizeBeforeBindingInterceptor implements HandlerInterceptor {

  private final Map<String, WebExpressionAuthorizationManager> managers = new ConcurrentHashMap<>();

  @Override
  public boolean preHandle(
      HttpServletRequest request, HttpServletResponse response, Object handler) {
    if (!(handler instanceof HandlerMethod method)) {
      return true;
    }
    var rule = method.getMethodAnnotation(PreAuthorize.class);
    if (rule == null) {
      rule = method.getBeanType().getAnnotation(PreAuthorize.class);
    }
    if (rule == null) {
      return true;
    }
    var authentication = SecurityContextHolder.getContext().getAuthentication();
    var manager = managers.computeIfAbsent(rule.value(), WebExpressionAuthorizationManager::new);
    var result = manager.authorize(() -> authentication, new RequestAuthorizationContext(request));
    if (result != null && !result.isGranted()) {
      if (authentication == null || authentication instanceof AnonymousAuthenticationToken) {
        throw new AuthenticationCredentialsNotFoundException("Sin sesión");
      }
      throw new AccessDeniedException("Sin permiso para " + request.getRequestURI());
    }
    return true;
  }
}
