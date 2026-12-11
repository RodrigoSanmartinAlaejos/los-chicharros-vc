package com.loschicharros.api.security;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Registra {@link AuthorizeBeforeBindingInterceptor} para toda la API. */
@Configuration
class AuthorizationWebConfig implements WebMvcConfigurer {

  @Override
  public void addInterceptors(InterceptorRegistry registry) {
    registry.addInterceptor(new AuthorizeBeforeBindingInterceptor()).addPathPatterns("/api/**");
  }
}
