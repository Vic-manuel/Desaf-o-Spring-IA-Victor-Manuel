// Archivo: services/impl/AttendeeService.java

package mx.txalcala.springia.services.impl;

import mx.txalcala.springia.dtos.RegisterRequestDTO;
import mx.txalcala.springia.models.Attendee;
import mx.txalcala.springia.repos.AttendeeRepo;
import mx.txalcala.springia.Utils.QrGenerator;
import org.springframework.stereotype.Service;
import java.util.UUID;
import java.util.Map;
import java.util.HashMap;

@Service
public class AttendeeService {

    private final AttendeeRepo attendeeRepo;

    public AttendeeService(AttendeeRepo attendeeRepo) {
        this.attendeeRepo = attendeeRepo;
    }

    public Map<String, String> registerAttendee(RegisterRequestDTO request) {
        // 1. Validar si el asistente ya existe por email
        if (attendeeRepo.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Un asistente con el email '" + request.getEmail() + "' ya existe.");
        }

        // 2. Generar un identificador único para el contenido del QR
        String qrContent = UUID.randomUUID().toString();

        // 3. Crear la nueva entidad Attendee
        Attendee newAttendee = Attendee.builder()
                .name(request.getName())
                .email(request.getEmail())
                .phone(request.getPhone())
                .qrCode(qrContent) // Guardamos el contenido del QR
                .build();

        // El @Builder no inicializa createdAt, lo hacemos manualmente o ajustamos el modelo.
        // La forma más fácil es usar el constructor
        Attendee finalAttendee = new Attendee(
                request.getName(),
                request.getEmail(),
                request.getPhone(),
                qrContent
        );


        // 4. Guardar el asistente en la base de datos
        attendeeRepo.save(finalAttendee);

        // 5. Generar la imagen del QR en Base64
        String qrCodeBase64 = QrGenerator.generateQrImageBase64(qrContent, 250, 250);

        // 6. Preparar la respuesta
        Map<String, String> response = new HashMap<>();
        response.put("name", finalAttendee.getName());
        response.put("email", finalAttendee.getEmail());
        response.put("qrCodeBase64", qrCodeBase64);

        return response;
    }
}