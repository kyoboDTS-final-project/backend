package com.kyobo.backend.api.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
// import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
// import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

@Configuration
public class ApiSecurityConfig {

  @Bean
  PasswordEncoder passwordEncoder() {
    return PasswordEncoderFactories.createDelegatingPasswordEncoder();
  }

  // TODO: jwt -> filter
  // Resource Server 의존성 + issuer-uri + 토큰 roles 클레임 후 아래를 해제하고 permitAll을 뺀다.
  // JWT의 roles를 ROLE_ADMIN 권한으로 바꾸지 않으면 hasRole이 항상 실패한다.
  // @Bean
  // JwtAuthenticationConverter jwtAuthenticationConverter() {
  //   JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
  //   roles.setAuthoritiesClaimName("roles");
  //   roles.setAuthorityPrefix("");
  //   JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
  //   converter.setJwtGrantedAuthoritiesConverter(roles);
  //   return converter;
  // }
  // @Bean
  // @Order(0)
  // SecurityFilterChain organizationJwtSecurityFilterChain(HttpSecurity http) throws Exception {
  //   http.securityMatcher("/organizations/**")
  //       .cors(Customizer.withDefaults())
  //       .csrf(csrf -> csrf.disable())
  //       .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())))
  //       .authorizeHttpRequests(auth -> auth.anyRequest().hasRole("ADMIN"));
  //   return http.build();
  // }
  @Bean
  @Order(0)
  SecurityFilterChain organizationSecurityFilterChain(HttpSecurity http) throws Exception {
    http.securityMatcher("/organizations/**")
        .cors(Customizer.withDefaults())
        .csrf(csrf -> csrf.disable())
        .authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
    return http.build();
  }
}
