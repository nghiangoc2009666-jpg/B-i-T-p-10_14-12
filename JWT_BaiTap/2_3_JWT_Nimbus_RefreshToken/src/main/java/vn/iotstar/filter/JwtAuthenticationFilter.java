package vn.iotstar.filter;

import java.io.IOException;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

import com.nimbusds.jwt.JWTClaimsSet;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import vn.iotstar.entity.TokenType;
import vn.iotstar.exceptions.InvalidTokenException;
import vn.iotstar.services.JwtService;
import vn.iotstar.services.TokenService;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

	/** Controller lay claims cua access token hien tai qua request attribute nay. */
	public static final String CLAIMS_ATTRIBUTE = "jwt.claims";

	private final HandlerExceptionResolver handlerExceptionResolver;
	private final JwtService jwtService;
	private final TokenService tokenService;
	private final UserDetailsService userDetailsService;

	public JwtAuthenticationFilter(JwtService jwtService, TokenService tokenService,
			UserDetailsService userDetailsService,
			@Qualifier("handlerExceptionResolver") HandlerExceptionResolver handlerExceptionResolver) {
		this.jwtService = jwtService;
		this.tokenService = tokenService;
		this.userDetailsService = userDetailsService;
		this.handlerExceptionResolver = handlerExceptionResolver;
	}

	@Override
	protected void doFilterInternal(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response,
			@NonNull FilterChain filterChain) throws ServletException, IOException {
		final String authHeader = request.getHeader("Authorization");

		if (authHeader == null || !authHeader.startsWith("Bearer ")) {
			filterChain.doFilter(request, response);
			return;
		}
		try {
			final String jwt = authHeader.substring(7).trim();

			// 1) Nimbus: chu ky + han dung + issuer + loai token (phai la ACCESS)
			JWTClaimsSet claims = jwtService.parseAndValidate(jwt, TokenType.ACCESS);

			// 2) DB: token co bi thu hoi / khong con ton tai khong?
			if (!tokenService.isActive(claims.getJWTID())) {
				throw new InvalidTokenException("Token has been revoked");
			}

			if (SecurityContextHolder.getContext().getAuthentication() == null) {
				UserDetails userDetails = userDetailsService.loadUserByUsername(claims.getSubject());
				UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(userDetails,
						null, userDetails.getAuthorities());
				authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
				SecurityContextHolder.getContext().setAuthentication(authToken);
			}
			request.setAttribute(CLAIMS_ATTRIBUTE, claims);
		} catch (Exception exception) {
			handlerExceptionResolver.resolveException(request, response, null, exception);
			return;
		}
		filterChain.doFilter(request, response);
	}
}
