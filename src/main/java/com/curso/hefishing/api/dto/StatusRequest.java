package com.curso.hefishing.api.dto;

import com.curso.hefishing.domain.Status;
import jakarta.validation.constraints.NotNull;

public record StatusRequest(

        @NotNull(message = "Status é obrigatório")
        Status status
) {
}
