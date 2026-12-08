package com.exemple.assistant.controller;

import com.google.genai.errors.ApiException;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

// Erreur du fournisseur du modele : reponse lisible au lieu d'une erreur 500
@RestControllerAdvice
public class ErreurFournisseurAdvice {

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<String> fournisseur(RuntimeException e) {
        // Spring AI enveloppe l'erreur du SDK Google : on remonte la chaine des causes
        for (Throwable cause = e; cause != null; cause = cause.getCause()) {
            if (cause instanceof ApiException api) {
                System.out.println("[assistant-service] fournisseur LLM : HTTP " + api.code());
                boolean quota = api.code() == 429;
                return ResponseEntity.status(quota ? HttpStatus.TOO_MANY_REQUESTS : HttpStatus.BAD_GATEWAY)
                        .contentType(MediaType.TEXT_PLAIN)
                        .body(quota ? "Quota du modele atteint, reessayez plus tard."
                                    : "Le service du modele est indisponible.");
            }
        }
        throw e; // autre erreur : traitement habituel
    }
}
