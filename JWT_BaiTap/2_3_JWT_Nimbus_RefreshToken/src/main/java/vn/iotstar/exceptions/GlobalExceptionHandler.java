package vn.iotstar.exceptions;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AccountStatusException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(Exception.class)
	public ProblemDetail handle(Exception ex) {
		if (ex instanceof TokenExpiredException) {
			return problem(HttpStatus.UNAUTHORIZED, ex, "The JWT token has expired");
		}
		if (ex instanceof InvalidTokenException) {
			return problem(HttpStatus.UNAUTHORIZED, ex, "The JWT token is invalid or revoked");
		}
		if (ex instanceof BadCredentialsException) {
			return problem(HttpStatus.UNAUTHORIZED, ex, "The username or password is incorrect");
		}
		if (ex instanceof AccountStatusException) {
			return problem(HttpStatus.FORBIDDEN, ex, "The account is locked or disabled");
		}
		if (ex instanceof AccessDeniedException) {
			return problem(HttpStatus.FORBIDDEN, ex, "You are not authorized to access this resource");
		}
		if (ex instanceof AuthenticationException) {
			return problem(HttpStatus.UNAUTHORIZED, ex, "Authentication failed");
		}
		if (ex instanceof DataIntegrityViolationException) {
			return problem(HttpStatus.CONFLICT, ex, "Email already exists");
		}
		if (ex instanceof HttpMessageNotReadableException) {
			return problem(HttpStatus.BAD_REQUEST, ex, "Request body is missing or malformed");
		}
		ex.printStackTrace();
		return problem(HttpStatus.INTERNAL_SERVER_ERROR, ex, "Unknown internal server error.");
	}

	private ProblemDetail problem(HttpStatus status, Exception ex, String description) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, ex.getMessage());
		pd.setProperty("description", description);
		return pd;
	}
}
