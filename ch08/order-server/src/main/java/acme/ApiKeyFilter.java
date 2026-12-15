package acme;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Only applications that know the key may call the tools. */
@Component
public class ApiKeyFilter extends OncePerRequestFilter {

    private final byte[] key;

    public ApiKeyFilter(@Value("${acme.mcp.api-key}") String key) {
        this.key = key.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
            HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String given = request.getHeader("X-API-Key");
        if (given == null || !MessageDigest.isEqual(key,
                given.getBytes(StandardCharsets.UTF_8))) {
            response.sendError(401);
            return;
        }
        chain.doFilter(request, response);
    }
}
