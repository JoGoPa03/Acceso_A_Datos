package es.florida.biblioteca.excepcion;

public class CredencialesIncorrectasException extends RuntimeException {
    public CredencialesIncorrectasException() {
        super("Email o contraseña incorrectos");
    }
}
