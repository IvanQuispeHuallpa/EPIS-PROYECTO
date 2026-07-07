package com.upt.sistema.shared.security;

import com.upt.sistema.modules.objetos.repository.UsuarioLoginRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class AccountStatusFilter extends OncePerRequestFilter {

    private final UsuarioLoginRepository usuarioLoginRepository;

    public AccountStatusFilter(UsuarioLoginRepository usuarioLoginRepository) {
        this.usuarioLoginRepository = usuarioLoginRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getName())
                && !request.getRequestURI().equals("/login")) {

            String username = auth.getName();
            boolean activo = usuarioLoginRepository.findByUsername(username)
                    .map(login -> Boolean.TRUE.equals(login.getActivo()))
                    .orElse(false);

            if (!activo) {
                SecurityContextHolder.clearContext();
                request.getSession().invalidate();
                response.sendRedirect(request.getContextPath() + "/login?cuenta=desactivada");
                return;
            }
        }

        chain.doFilter(request, response);
    }
}
