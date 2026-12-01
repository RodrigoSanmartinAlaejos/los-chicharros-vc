package com.loschicharros.api.common.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.regex.Pattern;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * IP real del visitante cuando la API está detrás del servidor SSR en Render (ADR-004).
 *
 * <p>En Render el SSR llama a la URL pública de la API, así que entre los dos hay otro proxy y
 * {@code X-Forwarded-For} acaba con la IP de salida del SSR: con {@code forward-headers-strategy:
 * native} todos los visitantes parecerían el mismo, y el límite de {@code /auth/**} y el bloqueo
 * por email + IP serían comunes. Por eso el SSR manda la IP que ha calculado en {@code X-Client-IP}
 * junto con el secreto compartido en {@code X-Proxy-Secret}; si el secreto coincide, {@link
 * HttpServletRequest#getRemoteAddr()} devuelve esa IP. Sin secreto configurado (en local) o si no
 * coincide, la petición sigue igual.
 *
 * <p>Va antes que cualquier otro filtro que use la IP ({@code AuthRateLimitFilter}).
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
@EnableConfigurationProperties(ProxyProperties.class)
public class ClientIpFilter extends OncePerRequestFilter {

  static final String CLIENT_IP_HEADER = "X-Client-IP";
  static final String SECRET_HEADER = "X-Proxy-Secret";
  private static final Pattern IPV4 =
      Pattern.compile("^(25[0-5]|2[0-4]\\d|1?\\d?\\d)(\\.(25[0-5]|2[0-4]\\d|1?\\d?\\d)){3}$");
  private static final Pattern IPV6 = Pattern.compile("^[0-9a-fA-F:.]{2,45}$");

  private final ProxyProperties properties;
  private final byte[] secret;

  public ClientIpFilter(ProxyProperties properties) {
    this.properties = properties;
    this.secret = properties.secret().getBytes(StandardCharsets.UTF_8);
  }

  @Override
  protected boolean shouldNotFilter(HttpServletRequest request) {
    return !properties.enabled();
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {
    var clientIp = trustedClientIp(request);
    chain.doFilter(clientIp == null ? request : withRemoteAddr(request, clientIp), response);
  }

  /**
   * La IP de {@code X-Client-IP} si llega con el secreto bueno y es una IP; si no, {@code null}.
   */
  private String trustedClientIp(HttpServletRequest request) {
    var sent = request.getHeader(SECRET_HEADER);
    var ip = request.getHeader(CLIENT_IP_HEADER);
    if (sent == null || ip == null) {
      return null;
    }
    // Comparación en tiempo constante, para no dar pistas del secreto por lo que tarda
    if (!MessageDigest.isEqual(secret, sent.getBytes(StandardCharsets.UTF_8))) {
      return null;
    }
    return ipLiteral(ip.strip());
  }

  /**
   * La IP normalizada si el texto es una IPv4 o una IPv6 escrita tal cual; si no, {@code null}. Con
   * esas formas {@link InetAddress#getByName} no consulta el DNS.
   */
  static String ipLiteral(String text) {
    if (!IPV4.matcher(text).matches() && !(text.contains(":") && IPV6.matcher(text).matches())) {
      return null;
    }
    try {
      return InetAddress.getByName(text).getHostAddress();
    } catch (UnknownHostException e) {
      return null;
    }
  }

  private static HttpServletRequest withRemoteAddr(HttpServletRequest request, String ip) {
    return new HttpServletRequestWrapper(request) {
      @Override
      public String getRemoteAddr() {
        return ip;
      }

      @Override
      public String getRemoteHost() {
        return ip;
      }
    };
  }
}
