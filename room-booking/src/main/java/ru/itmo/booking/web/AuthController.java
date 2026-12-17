package ru.itmo.booking.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.itmo.booking.dto.Credentials;
import ru.itmo.booking.dto.TokenResponse;
import ru.itmo.booking.service.AuthService;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService auth;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public void register(@Valid @RequestBody Credentials credentials) {
        auth.register(credentials);
    }

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody Credentials credentials, HttpServletRequest request) {
        return auth.login(credentials, request.getRemoteAddr());
    }
}
