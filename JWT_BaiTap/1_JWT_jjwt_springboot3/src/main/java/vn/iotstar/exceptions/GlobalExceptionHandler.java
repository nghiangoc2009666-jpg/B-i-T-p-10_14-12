package vn.iotstar.exceptions;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AccountStatusException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.security.SignatureException;

@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(Exception.class)
	public ProblemDetail handleSecurityException(Exception exception) {
		exception.printStackTrace(); // TODO: gui stack trace toi cong cu observability

		if (exception instanceof BadCredentialsException) {
			return problem(HttpStatus.UNAUTHORIZED, exception, "The username or password is incorrect");
		}
		if (exception instanceof AccountStatusException) {
			return problem(HttpStatus.FORBIDDEN, exception, "The account is locked");
		}
		if (exception instanceof AccessDeniedException) {
			return problem(HttpStatus.FORBIDDEN, exception, "You are not authorized to access this resource");
		}
		if (exception instanceof ExpiredJwtException) {
			return problem(HttpStatus.UNAUTHORIZED, exception, "The JWT token has expired");
		}
		if (exception instanceof SignatureException) {
			return problem(HttpStatus.UNAUTHORIZED, exception, "The JWT signature is invalid");
		}
		if (exception instanceof JwtException) { // token sai dinh dang, khong ho tro...
			return problem(HttpStatus.UNAUTHORIZED, exception, "The JWT token is invalid");
		}
		if (exception instanceof AuthenticationException) {
			return problem(HttpStatus.UNAUTHORIZED, exception, "Authentication failed");
		}
		if (exception instanceof DataIntegrityViolationException) {
			return problem(HttpStatus.CONFLICT, exception, "Email already exists");
		}
		return problem(HttpStatus.INTERNAL_SERVER_ERROR, exception, "Unknown internal server error.");
	}

	private ProblemDetail problem(HttpStatus status, Exception ex, String description) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, ex.getMessage());
		pd.setProperty("description", description);
		return pd;
	}
}
