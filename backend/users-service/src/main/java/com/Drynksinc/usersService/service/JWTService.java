package com.Drynksinc.usersService.service;

import com.Drynksinc.usersService.model.User;
import com.Drynksinc.usersService.repository.UserRepository;
import lombok.AllArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

import java.time.Instant;
import java.time.LocalDate;
import java.time.Period;


@Service
@AllArgsConstructor
public class JWTService {
    private final JwtEncoder jwtEncoder; // Gera o token
    private final UserRepository userRepository;

    public String createToken(Authentication authentication) {

        User user = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new UsernameNotFoundException(String.format("Usuário %s não encontrado.", authentication.getName())));

        boolean isAdult = false;
        if (user.getBirthDate() != null) {
            int age = Period.between(user.getBirthDate(), LocalDate.now()).getYears();
            if (age >= 18) { isAdult = true; }

        }

        Instant now = Instant.now();

        //conjunto de dados do Token
        JwtClaimsSet claimsSet = JwtClaimsSet.builder() //Classe.builder.caracteristicas.build()
                .issuer("self")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(86400))
                .subject(authentication.getName())
                .claim("userId", user.getId())
                .claim("isAdult", isAdult)
                .build();


        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();

        return jwtEncoder.encode(JwtEncoderParameters.from(header, claimsSet)).getTokenValue();

    }

}
