package com.grupo6.trabajodssd.backend.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class OfertaRequestDto {

    //@NotBlank(message = "El nombre de la ONG es obligatorio")
    private String ongNombre;

    @NotBlank(message = "El detalle del recurso o personal ofrecido es obligatorio")
    private String recursoOfrecido;

    @NotNull(message = "La cantidad ofrecida es obligatoria")
    @Min(value = 1, message = "La cantidad ofrecida debe ser al menos 1")
    private Integer cantidadOfrecida;

    private String observaciones;

    private Long recursoNacionalId;

    private Boolean esConsumible;
}
