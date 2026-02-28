package com.thy.route.dto.response;

import com.thy.route.entity.Transportation;
import com.thy.route.entity.TransportationType;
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
public class TransportationResponse {

    private Long id;
    private LocationResponse originLocation;
    private LocationResponse destinationLocation;
    private TransportationType transportationType;
    private String company;
    private BigDecimal price;
    private List<Integer> operatingDays;

    public static TransportationResponse from(Transportation entity) {
        return TransportationResponse.builder()
                .id(entity.getId())
                .originLocation(LocationResponse.from(entity.getOriginLocation()))
                .destinationLocation(LocationResponse.from(entity.getDestinationLocation()))
                .transportationType(entity.getTransportationType())
                .company(entity.getCompany())
                .price(entity.getPrice())
                .operatingDays(entity.getOperatingDays())
                .build();
    }
}
