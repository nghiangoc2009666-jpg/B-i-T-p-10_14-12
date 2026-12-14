package vn.iotstar.exceptions;

public class TokenExpiredException extends InvalidTokenException {
	private static final long serialVersionUID = 1L;

	public TokenExpiredException(String message) {
		super(message);
	}
}
