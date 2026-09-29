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
public class LoteRequestDto {

    @NotBlank(message = "El nombre del lote/recurso es obligatorio")
    private String nombre;

    @NotBlank(message = "La categoría es obligatoria (ej: SALUD, ALIMENTOS, LOGISTICA)")
    private String categoria;

    @NotNull(message = "La cantidad requerida es obligatoria")
    @Min(value = 1, message = "La cantidad requerida debe ser al menos 1")
    private Integer cantidadRequerida;

    @NotBlank(message = "La unidad de medida es obligatoria (ej: personas, raciones, litros)")
    private String unidadMedida;
}
