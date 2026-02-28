package com.thy.route.dto.request;

import com.thy.route.entity.TransportationType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TransportationRequest {

    @NotNull(message = "Origin location ID is required")
    private Long originLocationId;

    @NotNull(message = "Destination location ID is required")
    private Long destinationLocationId;

    @NotNull(message = "Transportation type is required")
    private TransportationType transportationType;

    private String company;

    @DecimalMin(value = "0.00", message = "Price must be positive")
    private BigDecimal price;

    @NotEmpty(message = "Operating days is required")
    private List<Integer> operatingDays;
}
