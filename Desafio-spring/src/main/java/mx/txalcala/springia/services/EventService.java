package mx.txalcala.springia.services;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import mx.txalcala.springia.Utils.QrGenerator;
import mx.txalcala.springia.models.Attendee;
import mx.txalcala.springia.repos.AttendeeRepo;

@Service
// @AllArgsConstructor
public class EventService {

    private final AttendeeRepo repo;

    // Esta propiedad tendrá el valor de la URL Base que se usará en los QR
    // Por ej: http://localhost:8080/api/event/scan/
    @Value("${app.qr.base-url}")
    private String qrBaseUrl;

    public EventService(AttendeeRepo repo) {
        this.repo = repo;
    }

    // Definiciones del Registro
    public Attendee register(String name, String email, String phone) {
        if (repo.existsByEmail(email)) {
            throw new IllegalArgumentException("Ya existe un registro con ese email.");
        }

        String qrCode = UUID.randomUUID().toString(); // QR único
        Attendee attendee = new Attendee(name, email, phone, qrCode);
        return repo.save(attendee);
    }

    // Generar un QR en base64 para mostrar en la web.
    public String buildQrImageBase64For(Attendee attendee) {
        // Construir la URL que contendrá el QR
        String targetUrl = qrBaseUrl.endsWith("/") ? qrBaseUrl + attendee.getQrCode()
                : qrBaseUrl + "/" + attendee.getQrCode();

        // LLamar a la clase utilitaria de QR Generator para generar la imagen en base
        // 64
        return QrGenerator.generateQrImageBase64(targetUrl, 400, 400);
    }

    // Que el QR como PNG pueda también descargarse como archivo.
    public byte[] buildQrImagePngFor(Attendee attendee) {

        try {
            // Construir la URL objetivo
            String targetUrl = qrBaseUrl.endsWith("/") ? qrBaseUrl + attendee.getQrCode()
                    : qrBaseUrl + "/" + attendee.getQrCode();

            // LLamar a la utilidad de QR Generator para generar el PNG
            return QrGenerator.generateQrImagePng(targetUrl, 400, 400);
        } catch (Exception ex) {
            throw new RuntimeException("Error generando QR PNG", ex);
        }

    }

    // Buscar al asistente por su código QR
    public Attendee findByQr(String qrCode) {
        return repo.findByQrCode(qrCode)
                .orElseThrow(() -> new RuntimeException("QR no encontrado"));
    }

}
