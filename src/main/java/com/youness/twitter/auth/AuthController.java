package com.youness.twitter.auth;


import com.youness.twitter.common.Snowflake;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;

@RestController
@RequestMapping("/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    record RegisterRequest (
            @NotBlank @Pattern(regexp = "[A-Za-z0-9_]{3,20}") String handle,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8, max = 72) String password){}

    record LoginRequest(@NotBlank String handle, @NotBlank String password){}

    record AuthResponse(String userId, String token) {}

    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final JwtEncoder jwt;
    private final Snowflake ids;

    private AuthResponse tokenFor(long userId) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(Long.toString(userId))
                .issuedAt(now)
                .expiresAt(now.plus(Duration.ofHours(24)))
                .build();
        String token = jwt.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims
        )).getTokenValue();
        return new AuthResponse(Long.toString(userId), token);
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    AuthResponse register(@Valid @RequestBody RegisterRequest req) {
        long id = ids.nextId();

        try{
            users.insert(id, req.handle().toLowerCase(Locale.ROOT)
                    , req.email.toLowerCase(Locale.ROOT),passwords.encode(req.password()));
        }catch (DuplicateKeyException e){
            throw new ResponseStatusException(HttpStatus.CONFLICT,"handle or email already used");
        }

        return tokenFor(id);
    }

    @PostMapping("/login")
    AuthResponse login(@Valid @RequestBody LoginRequest req) {
        var user = users.findByHandle(req.handle().toLowerCase(Locale.ROOT))
                .filter(u-> passwords.matches(req.password(), u.passwordHash()))
                .orElseThrow(()-> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "bad credentials"));

        return tokenFor(user.id());
    }
}