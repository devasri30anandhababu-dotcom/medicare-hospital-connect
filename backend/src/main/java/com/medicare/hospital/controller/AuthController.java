package com.medicare.hospital.controller;

import com.medicare.hospital.dto.AuthDtos;
import com.medicare.hospital.dto.CommonDtos;
import com.medicare.hospital.security.SecurityUtils;
import com.medicare.hospital.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken token) {
        return Map.of("token", token.getToken(), "headerName", token.getHeaderName());
    }

    @PostMapping("/register")
    public ResponseEntity<AuthDtos.UserSessionResponse> register(
            @Valid @RequestBody AuthDtos.PatientRegisterRequest request,
            HttpServletRequest httpReq) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(authService.registerPatient(request, httpReq));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthDtos.UserSessionResponse> login(
            @Valid @RequestBody AuthDtos.LoginRequest request,
            HttpServletRequest httpReq,
            HttpServletResponse httpRes) {
        return ResponseEntity.ok(authService.login(request, httpReq, httpRes));
    }

    @PostMapping("/logout")
    public ResponseEntity<CommonDtos.MessageResponse> logout(
            HttpServletRequest httpReq,
            HttpServletResponse httpRes) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null) {
            new SecurityContextLogoutHandler().logout(httpReq, httpRes, auth);
        }
        return ResponseEntity.ok(new CommonDtos.MessageResponse("You have been logged out securely."));
    }

    @GetMapping("/me")
    public ResponseEntity<AuthDtos.UserSessionResponse> me() {
        return ResponseEntity.ok(authService.getCurrentSession(SecurityUtils.getCurrentUserId()));
    }
}
