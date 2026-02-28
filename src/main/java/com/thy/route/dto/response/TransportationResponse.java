package com.thy.route.dto.response;

import com.thy.route.entity.Transportation;
import com.thy.route.entity.TransportationType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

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
    private List<Integer> operatingDays;

    public static TransportationResponse from(Transportation entity) {
        return TransportationResponse.builder()
                .id(entity.getId())
                .originLocation(LocationResponse.from(entity.getOriginLocation()))
                .destinationLocation(LocationResponse.from(entity.getDestinationLocation()))
                .transportationType(entity.getTransportationType())
                .operatingDays(entity.getOperatingDays())
                .build();
    }
}
