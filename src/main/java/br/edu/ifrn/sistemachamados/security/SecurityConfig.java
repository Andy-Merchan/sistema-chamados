package br.edu.ifrn.sistemachamados.security;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final RestAuthenticationEntryPoint authenticationEntryPoint;
    private final RestAccessDeniedHandler accessDeniedHandler;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .authorizeHttpRequests(auth -> auth
                        // Endpoints públicos de autenticação e documentação
                        .requestMatchers(HttpMethod.POST, "/auth/registrar", "/auth/login").permitAll()
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()

                        // Setores e categorias: leitura para autenticados; escrita apenas para ADMIN
                        .requestMatchers(HttpMethod.GET, "/setores/**", "/categorias/**").authenticated()
                        .requestMatchers("/setores/**", "/categorias/**").hasRole("ADMIN")

                        // Chamados por usuário: verificado via @PreAuthorize (ADMIN ou próprio usuário)
                        .requestMatchers(HttpMethod.GET, "/usuarios/*/chamados").authenticated()
                        // Gestão de usuários e técnicos: apenas ADMIN
                        .requestMatchers("/usuarios/**").hasRole("ADMIN")

                        // Chamados: regras por perfil + verificação de dono/setor no Service
                        .requestMatchers(HttpMethod.POST, "/chamados").hasRole("SOLICITANTE")
                        .requestMatchers(HttpMethod.PATCH, "/chamados/*/cancelar").hasRole("SOLICITANTE")
                        .requestMatchers(HttpMethod.PATCH, "/chamados/*/assumir", "/chamados/*/resolver").hasRole("TECNICO")
                        .requestMatchers(HttpMethod.POST, "/chamados/*/interacoes").hasAnyRole("SOLICITANTE", "TECNICO")
                        .requestMatchers(HttpMethod.GET, "/chamados/**").authenticated()

                        .anyRequest().authenticated())
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
}
