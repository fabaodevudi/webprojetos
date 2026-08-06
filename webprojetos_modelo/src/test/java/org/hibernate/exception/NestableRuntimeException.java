package org.hibernate.exception;

public class NestableRuntimeException extends RuntimeException {
    public NestableRuntimeException(String message) {
        super(message);
    }
    public NestableRuntimeException(String message, Throwable cause) {
        super(message, cause);
    }
    public NestableRuntimeException(Throwable cause) {
        super(cause);
    }
    public NestableRuntimeException() {
        super();
    }
}
