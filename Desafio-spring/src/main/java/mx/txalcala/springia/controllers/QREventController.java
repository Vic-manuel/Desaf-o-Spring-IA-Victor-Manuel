package mx.txalcala.springia.controllers;

import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;
import mx.txalcala.springia.models.Attendee;
import mx.txalcala.springia.services.EventService;

@RestController
@RequestMapping("/api/event")
@RequiredArgsConstructor
public class QREventController {

    private final EventService service;

    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(@RequestBody Map<String, String> body) {
        String name = body.get("name");
        String email = body.get("email");
        String phone = body.get("phone");

        // Validaciones básicas
        if (name == null || email == null) {
            return ResponseEntity
                    .badRequest()
                    .body(Map.of("error", "Name y email son obligatorios"));
        }

        // Registrar asistente y generar QR
        Attendee saved = service.register(name, email, phone);
        String qrImageBase64 = service.buildQrImageBase64For(saved);

        // Retornams datos del asistente y QR en base 64
        return ResponseEntity.ok(Map.of(
                "id", saved.getId(),
                "qrCode", saved.getQrCode(),
                "qrImageBase64", "data:image/png;base64," + qrImageBase64));
    }

    @GetMapping("/scan/{qrCode}")
    public ResponseEntity<Map<String, Object>> scan(@PathVariable String qrCode) {
        try {
            // Buscar asistente por QR
            Attendee attendee = service.findByQr(qrCode);

            return ResponseEntity.ok(Map.of(
                    "id", attendee.getId(),
                    "name", attendee.getName(),
                    "email", attendee.getEmail(),
                    "phone", attendee.getPhone(),
                    "createdAt", attendee.getCreatedAt()));
        } catch (RuntimeException e) {
            // Si no existe el QR, devolver un 400 con un mensaje
            return ResponseEntity
                    .badRequest()
                    .body(Map.of("error", "Código QR no pertenece a ningún asistente"));
        }
    }

    @GetMapping("/qr/{qrCode}")
    public ResponseEntity<?> downloadQr(@PathVariable String qrCode) {
        try {
            // Buscar asistente por QR
            Attendee attendee = service.findByQr(qrCode);

            // Generar el código QR como PNG (byte array)
            byte[] pngData = service.buildQrImagePngFor(attendee);

            // Retornar un archivo PNG visualizable/descargable
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename=\"qr_" + attendee.getId() + ".png\"")
                    .contentType(MediaType.IMAGE_PNG)
                    .body(pngData);
        } catch (RuntimeException e) {
            // Si no existe el QR, devolver un 400 con un mensaje
            Map<String, String> errorBody = Map.of("error", "Código QR no pertenece a ningún asistente");
            return ResponseEntity.badRequest().body(errorBody);
        }
    }

}
