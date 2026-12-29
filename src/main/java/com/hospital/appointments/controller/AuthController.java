package com.hospital.appointments.controller;

import com.hospital.appointments.dto.AuthDtos.*;
import com.hospital.appointments.exception.ApiException;
import com.hospital.appointments.service.AccountService;
import jakarta.servlet.http.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AccountService accounts;
    private final AuthenticationManager manager;
    private final SecurityContextRepository contexts;
    public AuthController(AccountService accounts,AuthenticationManager manager,SecurityContextRepository contexts) {
        this.accounts=accounts;this.manager=manager;this.contexts=contexts;
    }
    @GetMapping("/csrf")
    public Map<String,String> csrf(CsrfToken token) {
        return Map.of("token",token.getToken(),"headerName",token.getHeaderName());
    }
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserView register(@Valid @RequestBody RegisterRequest request) { return accounts.register(request); }
    @PostMapping("/login")
    public UserView login(@Valid @RequestBody LoginRequest request,HttpServletRequest servletRequest,HttpServletResponse response) {
        AccountService.validatePassword(request.password());
        try {
            Authentication authentication=manager.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(
                    AccountService.normalizeEmail(request.email()),request.password()));
            servletRequest.getSession(true);
            servletRequest.changeSessionId();
            var context=SecurityContextHolder.createEmptyContext();
            context.setAuthentication(authentication);
            SecurityContextHolder.setContext(context);
            contexts.saveContext(context,servletRequest,response);
            return UserView.of(accounts.byEmail(authentication.getName()));
        } catch(AuthenticationException e) {
            throw new ApiException(HttpStatus.UNAUTHORIZED,"INVALID_CREDENTIALS","Invalid email or password. Please try again.");
        }
    }
    @GetMapping("/me")
    public UserView me(Authentication authentication) { return UserView.of(accounts.byEmail(authentication.getName())); }
    @PostMapping("/logout")
    public Map<String,String> logout(HttpServletRequest request) {
        var session=request.getSession(false);
        if(session!=null) session.invalidate();
        SecurityContextHolder.clearContext();
        return Map.of("message","Signed out successfully.");
    }
}
