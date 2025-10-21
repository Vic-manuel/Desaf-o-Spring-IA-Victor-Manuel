package mx.txalcala.springia.dtos;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class SemanticSearchRequestDTO {

    @NotBlank(message = "El nombre no puede estar vacío")
    private String name;

    @NotBlank(message = "El mensaje no puede estar vacío")
    private String message;
}