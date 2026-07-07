package com.upt.sistema.shared.security;

import com.upt.sistema.modules.objetos.model.UsuarioLogin;
import com.upt.sistema.modules.objetos.repository.UsuarioLoginRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {

    private final AccountStatusFilter accountStatusFilter;
    private final LoginProtectionFilter loginProtectionFilter;
    private final LoginProtectionService loginProtection;

    public SecurityConfig(AccountStatusFilter accountStatusFilter,
                          LoginProtectionFilter loginProtectionFilter,
                          LoginProtectionService loginProtection) {
        this.accountStatusFilter = accountStatusFilter;
        this.loginProtectionFilter = loginProtectionFilter;
        this.loginProtection = loginProtection;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .addFilterBefore(loginProtectionFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(accountStatusFilter, UsernamePasswordAuthenticationFilter.class)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/login", "/css/**", "/js/**", "/img/**", "/images/**").permitAll()
                        .requestMatchers("/rsu", "/rsu/**").hasAnyRole("ADMIN", "TUTOR", "ALUMNO")
                        .requestMatchers("/tutoria/seguimiento", "/tutoria/citacion", "/tutoria/entrevista", "/tutoria/inasistencia",
                                "/tutoria/justificacion/revisar", "/tutoria/charla", "/tutoria/comunicado")
                        .hasAnyRole("ADMIN", "TUTOR")
                        .requestMatchers("/tutoria/calificaciones", "/tutoria/calificaciones/**").hasAnyRole("ADMIN", "DOCENTE")
                        .requestMatchers("/tutoria", "/tutoria/**").hasAnyRole("ADMIN", "TUTOR", "DOCENTE", "ALUMNO")
                        .requestMatchers("/uploads/**")
                        .authenticated()
                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/login")
                        .failureHandler(authenticationFailureHandler())
                        .successHandler(authenticationSuccessHandler())
                        .permitAll())
                .logout(logout -> logout
                        .deleteCookies("JSESSIONID")
                        .invalidateHttpSession(true)
                        .logoutSuccessUrl("/login?logout=true")
                        .permitAll())
                .exceptionHandling(ex -> ex.accessDeniedPage("/acceso-denegado"));
        return http.build();
    }

    private AuthenticationSuccessHandler authenticationSuccessHandler() {
        return (HttpServletRequest request, HttpServletResponse response,
                org.springframework.security.core.Authentication authentication) -> {
            loginProtection.recordSuccess(request);
            response.sendRedirect(request.getContextPath() + "/dashboard");
        };
    }

    private AuthenticationFailureHandler authenticationFailureHandler() {
        return (HttpServletRequest request, HttpServletResponse response,
                org.springframework.security.core.AuthenticationException exception) -> {
            loginProtection.recordFailure(request);
            response.sendRedirect(request.getContextPath() + "/login?error=true");
        };
    }

    @Bean
    public UserDetailsService userDetailsService(UsuarioLoginRepository usuarioLoginRepository) {
        return username -> {
            if (username == null || (!username.toLowerCase().endsWith("@virtual.upt.pe") && !username.toLowerCase().endsWith("@upt.pe"))) {
                throw new UsernameNotFoundException("Debe ingresar con su correo institucional @virtual.upt.pe o @upt.pe");
            }
            UsuarioLogin login = usuarioLoginRepository.findByUsername(username)
                    .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado: " + username));
            String rol = login.getUsuario().getTipoUsuario().toUpperCase();
            return User.withUsername(login.getUsername())
                    .password(login.getPasswordHash())
                    .roles(rol)
                    .accountLocked(!Boolean.TRUE.equals(login.getActivo()))
                    .disabled(!Boolean.TRUE.equals(login.getActivo()))
                    .build();
        };
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new PasswordEncoder() {
            @Override public String encode(CharSequence raw) { return raw.toString(); }
            @Override public boolean matches(CharSequence raw, String encoded) { return raw.toString().equals(encoded); }
        };
    }
}
