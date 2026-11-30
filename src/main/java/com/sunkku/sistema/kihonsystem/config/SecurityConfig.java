
package com.sunkku.sistema.kihonsystem.config;

import com.sunkku.sistema.kihonsystem.security.CustomUserDetailsService;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

        @Bean
        public DaoAuthenticationProvider authenticationProvider(
                        CustomUserDetailsService userDetailsService,
                        PasswordEncoder passwordEncoder) {

                DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);

                provider.setPasswordEncoder(passwordEncoder);

                return provider;
        }

        @Bean
        public SecurityFilterChain securityFilterChain(
                        HttpSecurity http,
                        DaoAuthenticationProvider authenticationProvider)
                        throws Exception {

                http
                                .authenticationProvider(authenticationProvider)

                                // Mantener protección CSRF habilitada
                                .csrf(Customizer.withDefaults())

                                .sessionManagement(session -> session
                                                .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))

                                .authorizeHttpRequests(auth -> auth

                                                // Consulta pública de tipos de documento para el checkout
                                                .requestMatchers(
                                                                HttpMethod.GET,
                                                                "/api/tipos-documento")
                                                .permitAll()

                                                // Búsqueda pública limitada de personas por documento para el checkout
                                                .requestMatchers(
                                                                HttpMethod.GET,
                                                                "/api/personas/buscar-documento")
                                                .permitAll()

                                                // Páginas públicas
                                                .requestMatchers(
                                                                "/",
                                                                "/login",
                                                                "/registro",
                                                                "/catalogo",
                                                                "/nosotros",
                                                                "/contacto",
                                                                "/seguimiento",
                                                                "/error",
                                                                "/css/**",
                                                                "/js/**",
                                                                "/img/**")
                                                .permitAll()

                                                // Consulta pública del catálogo
                                                .requestMatchers(
                                                                HttpMethod.GET,
                                                                "/api/productos/**",
                                                                "/api/categorias/**",
                                                                "/api/servicios/**")
                                                .permitAll()

                                                // Creación de compras desde el catálogo
                                                .requestMatchers(HttpMethod.POST, "/api/checkout")
                                                .permitAll()

                                                // Cotización pública del carrito
                                                .requestMatchers(HttpMethod.POST, "/api/checkout/cotizar")
                                                .permitAll()

                                                // Consulta pública del estado de un pedido
                                                .requestMatchers(HttpMethod.GET, "/api/checkout/estado")
                                                .permitAll()

                                                // Consulta de autenticación del usuario
                                                .requestMatchers("/api/auth/me")
                                                .authenticated()

                                                // Panel administrativo
                                                .requestMatchers("/admin/**")
                                                .hasRole("ADMINISTRADOR")

                                                // Todas las demás APIs requieren administrador
                                                .requestMatchers("/api/**")
                                                .hasRole("ADMINISTRADOR")

                                                // Cualquier otra ruta requiere administrador
                                                .anyRequest()
                                                .hasRole("ADMINISTRADOR"))

                                .formLogin(form -> form
                                                .loginPage("/login")
                                                .loginProcessingUrl("/login")
                                                .defaultSuccessUrl("/admin/admin", true)
                                                .failureUrl("/login?error")
                                                .permitAll())

                                .httpBasic(Customizer.withDefaults())

                                .logout(logout -> logout
                                                .logoutUrl("/logout")
                                                .logoutSuccessUrl("/login?logout")
                                                .invalidateHttpSession(true)
                                                .clearAuthentication(true)
                                                .deleteCookies("JSESSIONID"));

                return http.build();
        }
}
