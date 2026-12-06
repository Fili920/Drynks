package com.Drynksinc.usersService.service;

import lombok.AllArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
@AllArgsConstructor
public class JWTService {
    private final JwtEncoder jwtEncoder; // Gera o token

    public String createToken(Authentication authentication) {
        Instant now = Instant.now();
        //conjunto de dados do Token
        JwtClaimsSet claimsSet = JwtClaimsSet.builder() //Classe.builder.caracteristicas.build()
                .issuer("self")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(3600))
                .subject(authentication.getName())
                .build();
        return jwtEncoder.encode(JwtEncoderParameters.from(claimsSet)).getTokenValue();
    }

}
