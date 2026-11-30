package mx.navostock.common.exception;

import java.util.Map;

/**
 * Cuerpo de las respuestas de error: código, mensaje y errores por campo.
 */
public record ApiError(String code, String message, Map<String, String> fields) {
}
