package mx.txalcala.springia.models;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "attendees", indexes = {
        @Index(name = "idx_qr_code", columnList = "qr_code", unique = true)
})
@Builder
public class Attendee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String email;
    private String phone;

    @Column(name = "qr_code", unique = true, nullable = false)
    private String qrCode;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    public Attendee(String name, String email, String phone, String qrCode) {
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.qrCode = qrCode;
        this.createdAt = OffsetDateTime.now();
    }

}
