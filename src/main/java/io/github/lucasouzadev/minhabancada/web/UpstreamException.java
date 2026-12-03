package io.github.lucasouzadev.minhabancada.web;

/** A TCGdex não respondeu ou respondeu algo que não dá para usar. */
public class UpstreamException extends RuntimeException {
    public UpstreamException(String message, Throwable cause) {
        super(message, cause);
    }
}
