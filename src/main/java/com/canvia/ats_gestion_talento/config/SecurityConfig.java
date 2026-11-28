package com.canvia.ats_gestion_talento.config;

import com.canvia.ats_gestion_talento.entity.Usuario;
import com.canvia.ats_gestion_talento.service.UsuarioService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.context.SecurityContextHolder;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService userDetailsService(UsuarioService usuarioService) {
        return correo -> {
            Usuario usuario = usuarioService.buscarPorCorreo(correo)
                    .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));
            return User.withUsername(usuario.getCorreo())
                    .password(usuario.getPasswordHash())
                    .roles(usuario.getRol())
                    .disabled(!"ACTIVO".equalsIgnoreCase(usuario.getEstado()))
                    .build();
        };
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(auth -> auth
                    .requestMatchers("/", "/login", "/registro", "/css/**", "/js/**", "/images/**", "/webjars/**").permitAll()
                    .requestMatchers("/reclutador/**").hasRole("RECLUTADOR")
                    .requestMatchers("/candidato/**").hasRole("CANDIDATO")
                    .requestMatchers("/cuenta/**").authenticated()
                    .anyRequest().authenticated())
                .formLogin(form -> form
                    .loginPage("/login")
                    .loginProcessingUrl("/login")
                    .usernameParameter("correo")
                    .passwordParameter("password")
                    .successHandler((request, response, authentication) -> {
                        boolean reclutador = authentication.getAuthorities().stream()
                                .anyMatch(a -> a.getAuthority().equals("ROLE_RECLUTADOR"));
                        String rolAutenticado = reclutador ? "RECLUTADOR" : "CANDIDATO";
                        String rolSeleccionado = request.getParameter("rol");

                        // El perfil elegido en el formulario debe coincidir con el rol real de la cuenta.
                        if (rolSeleccionado == null || !rolAutenticado.equalsIgnoreCase(rolSeleccionado.trim())) {
                            SecurityContextHolder.clearContext();
                            HttpSession session = request.getSession(false);
                            if (session != null) {
                                session.invalidate();
                            }
                            response.sendRedirect(request.getContextPath() + "/login?rolMismatch");
                            return;
                        }

                        String destino = reclutador ? "/reclutador/dashboard" : "/candidato/vacantes";
                        response.sendRedirect(request.getContextPath() + destino);
                    })
                    .failureUrl("/login?error")
                    .permitAll())
                .logout(logout -> logout
                    .logoutUrl("/logout")
                    .logoutSuccessUrl("/login?logout")
                    .invalidateHttpSession(true)
                    .clearAuthentication(true)
                    .deleteCookies("JSESSIONID")
                    .permitAll());
        return http.build();
    }
}
