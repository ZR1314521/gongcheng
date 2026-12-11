package cn.edu.cjlu.inkflow.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Service
public class JwtService {
    private final SecretKey key;
    private final long expireMillis;
    public JwtService(@Value("${app.jwt-secret}") String secret, @Value("${app.jwt-expire-hours}") long hours) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expireMillis = hours * 3600_000;
    }
    public String create(Long userId, String username) {
        return Jwts.builder().setSubject(String.valueOf(userId)).claim("username", username)
                .setIssuedAt(new Date()).setExpiration(new Date(System.currentTimeMillis() + expireMillis))
                .signWith(key).compact();
    }
    public Long parseUserId(String token) {
        Claims claims = Jwts.parserBuilder().setSigningKey(key).build().parseClaimsJws(token).getBody();
        return Long.valueOf(claims.getSubject());
    }
}
