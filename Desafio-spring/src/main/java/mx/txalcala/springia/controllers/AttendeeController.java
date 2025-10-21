package mx.txalcala.springia.controllers;

import mx.txalcala.springia.dtos.RegisterRequestDTO;
import mx.txalcala.springia.dtos.SemanticSearchRequestDTO;

import mx.txalcala.springia.services.impl.SemanticSearchService;

import mx.txalcala.springia.services.impl.AttendeeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.Map;

@RestController
@RequestMapping("/api/attendees") // Buena práctica usar un prefijo como /api/
public class AttendeeController {

    private final AttendeeService attendeeService;
    private final SemanticSearchService semanticSearchService;

    public AttendeeController(AttendeeService attendeeService, SemanticSearchService semanticSearchService) {
        this.attendeeService = attendeeService;
        this.semanticSearchService = semanticSearchService;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequestDTO request) {
        try {
            Map<String, String> response = attendeeService.registerAttendee(request);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            // Manejar en el caso de email duplicado
            return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
        } catch (Exception e) {
            // Manejar otros posibles errores
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error al registrar el asistente: " + e.getMessage());
        }
    }

    @PostMapping("/pdf") // El requerimiento pide /pdf, lo ponemos aquí
    public ResponseEntity<?> semanticPdfSearch(@Valid @RequestBody SemanticSearchRequestDTO request) {
        try {
            Map<String, Object> response = semanticSearchService.performSemanticSearch(request);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            // Manejar asistente no encontrados o no existentes
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error en la búsqueda semántica: " + e.getMessage());
        }
    }
}