package com.foodexpress.restaurant.config;

import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

public final class AuthUtil {
  private AuthUtil() {}
  public static String sub(JwtAuthenticationToken a) { return a.getToken().getSubject(); }
  public static boolean isAdmin(JwtAuthenticationToken a) {
    return a.getAuthorities().stream().anyMatch(g -> g.getAuthority().equals("ROLE_ADMIN"));
  }
}
