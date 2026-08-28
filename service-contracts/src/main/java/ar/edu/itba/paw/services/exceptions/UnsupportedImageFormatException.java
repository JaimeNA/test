package ar.edu.itba.paw.services.exceptions;

/**
 * Los bytes recibidos no son ninguno de los formatos de imagen aceptados.
 * El form ya valida el archivo antes de llegar aca: esto cubre el caso de
 * un cliente que no pasa por el form.
 */
public class UnsupportedImageFormatException extends RuntimeException {

    public UnsupportedImageFormatException() {
        super("El archivo no es una imagen en un formato soportado");
    }
}
