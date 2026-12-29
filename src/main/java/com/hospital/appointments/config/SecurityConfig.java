package com.hospital.appointments.config;

import com.hospital.appointments.repository.AccountRepository;
import com.hospital.appointments.service.AccountService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import java.io.IOException;

@Configuration
public class SecurityConfig {
    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }
    @Bean UserDetailsService userDetailsService(AccountRepository repository) {
        return email -> repository.findByEmail(AccountService.normalizeEmail(email))
                .map(a -> User.withUsername(a.email()).password(a.passwordHash()).roles(a.role().name()).build())
                .orElseThrow(() -> new UsernameNotFoundException("Invalid email or password"));
    }
    @Bean AuthenticationManager authenticationManager(UserDetailsService users,PasswordEncoder encoder) {
        DaoAuthenticationProvider provider=new DaoAuthenticationProvider(users);
        provider.setPasswordEncoder(encoder);
        return new ProviderManager(provider);
    }
    @Bean SecurityContextRepository securityContextRepository() { return new HttpSessionSecurityContextRepository(); }
    @Bean SecurityFilterChain security(HttpSecurity http,SecurityContextRepository contexts) throws Exception {
        http
            .securityContext(c -> c.securityContextRepository(contexts).requireExplicitSave(true))
            .csrf(c -> c.csrfTokenRepository(new HttpSessionCsrfTokenRepository()))
            .authorizeHttpRequests(a -> a
                .requestMatchers("/","/index.html","/styles.css","/app.js","/favicon.svg","/api/auth/csrf","/api/auth/register","/api/auth/login","/api/doctors","/api/doctors/*/slots").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers("/api/appointments/**").hasRole("PATIENT")
                .requestMatchers("/api/auth/me").authenticated()
                .requestMatchers("/api/auth/logout").permitAll()
                .requestMatchers("/error").permitAll()
                .anyRequest().denyAll()
            )
            .exceptionHandling(e -> e
                .authenticationEntryPoint((req,res,ex) -> respond(res,401,"UNAUTHENTICATED","Please sign in to continue."))
                .accessDeniedHandler((req,res,ex) -> respond(res,403,"FORBIDDEN","Access denied, or your session security token expired. Refresh and try again."))
            )
            .headers(h->h.contentSecurityPolicy(c->c.policyDirectives("default-src 'self'; script-src 'self'; style-src 'self'; img-src 'self' data:; object-src 'none'; base-uri 'none'; frame-ancestors 'none'; form-action 'self'")))
            .formLogin(f->f.disable()).httpBasic(b->b.disable()).logout(l->l.disable());
        return http.build();
    }
    private static void respond(HttpServletResponse response,int status,String code,String message)throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"status\":"+status+",\"code\":\""+code+"\",\"message\":\""+message+"\"}");
    }
}
