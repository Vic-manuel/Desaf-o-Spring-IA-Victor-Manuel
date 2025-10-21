package mx.txalcala.springia.repos;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import mx.txalcala.springia.models.Attendee;

public interface AttendeeRepo extends JpaRepository<Attendee, Long> {

    // Buscar un asistente mediante su código QR.
    // Devolver un tipo Optional: con el asistente si existe, o vacío si no.

    // Queries named or queries derivadas
    Optional<Attendee> findByQrCode(String qrCode);

    // Verificar si existe un asistente con un email específico.
    boolean existsByEmail(String email);
    // Buscar un asistente por su nombre
    Optional<Attendee> findByName(String name);

}
