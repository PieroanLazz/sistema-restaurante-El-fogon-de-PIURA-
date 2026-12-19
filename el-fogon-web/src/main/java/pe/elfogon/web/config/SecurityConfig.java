package pe.elfogon.web.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import pe.elfogon.web.service.UsuarioDetailsService;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider(UsuarioDetailsService uds, PasswordEncoder encoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(uds);
        provider.setPasswordEncoder(encoder);
        return provider;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http,
                                           org.springframework.security.authentication.AuthenticationProvider authProvider) throws Exception {
        http
            .authenticationProvider(authProvider)
            .authorizeHttpRequests(auth -> auth
                // Recursos públicos
                .requestMatchers("/css/**", "/js/**", "/img/**", "/favicon.ico", "/error", "/403").permitAll()
                .requestMatchers("/actuator/health", "/actuator/info").permitAll()
                // Carta digital, carrito, checkout, seguimiento y reservas públicas
                .requestMatchers("/login", "/carta", "/carrito/**", "/checkout/**", "/pedido/**",
                        "/reservar", "/api/public/**").permitAll()
                // API de administración (HTTP Basic + rol ADMIN)
                .requestMatchers("/api/**").hasRole("ADMIN")
                // Operación diaria por rol
                .requestMatchers("/cocina/**").hasAnyRole("COCINA", "ADMIN")
                .requestMatchers("/caja/**").hasAnyRole("ADMIN", "CAJA", "MOZO")
                .requestMatchers("/mesas/**").hasAnyRole("ADMIN", "MOZO", "CAJA")
                .requestMatchers("/reservas/**").hasAnyRole("ADMIN", "MOZO")
                .requestMatchers("/reportes/**").hasAnyRole("ADMIN", "CAJA")
                .requestMatchers("/clientes/**", "/pedidos/**").hasAnyRole("ADMIN", "CAJA", "MOZO")
                .requestMatchers("/platos/**").hasAnyRole("ADMIN", "COCINA")
                // Configuración del sistema: solo administración
                .requestMatchers("/categorias/**", "/zonas/**", "/cupones/**", "/usuarios/**",
                        "/configuracion/**").hasRole("ADMIN")
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .defaultSuccessUrl("/", true)
                .failureUrl("/login?error")
                .permitAll())
            .logout(logout -> logout
                .logoutUrl("/logout")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .logoutSuccessHandler((request, response, authentication) ->
                        response.sendRedirect(request.getContextPath() + "/login?logout"))
                .permitAll())
            .httpBasic(Customizer.withDefaults())
            // La API REST se consume sin token CSRF (autenticación Basic)
            .csrf(csrf -> csrf.ignoringRequestMatchers("/api/**"))
            .exceptionHandling(ex -> ex
                .defaultAuthenticationEntryPointFor(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),
                        new AntPathRequestMatcher("/api/**"))
                .defaultAuthenticationEntryPointFor(new LoginUrlAuthenticationEntryPoint("/login"),
                        new AntPathRequestMatcher("/**"))
                .accessDeniedPage("/403"));
        return http.build();
    }
}
