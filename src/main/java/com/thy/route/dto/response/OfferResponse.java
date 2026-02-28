package com.thy.route.dto.response;

import com.thy.route.entity.Offer;
import com.thy.route.entity.TransportationType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OfferResponse implements Serializable {

    private Long id;
    private String title;
    private String description;
    private LocationResponse originLocation;
    private LocationResponse destinationLocation;
    private TransportationType transportationType;
    private BigDecimal discountPercentage;
    private LocalDate validFrom;
    private LocalDate validTo;
    private Boolean active;

    public static OfferResponse from(Offer entity) {
        return OfferResponse.builder()
                .id(entity.getId())
                .title(entity.getTitle())
                .description(entity.getDescription())
                .originLocation(entity.getOriginLocation() != null
                        ? LocationResponse.from(entity.getOriginLocation()) : null)
                .destinationLocation(entity.getDestinationLocation() != null
                        ? LocationResponse.from(entity.getDestinationLocation()) : null)
                .transportationType(entity.getTransportationType())
                .discountPercentage(entity.getDiscountPercentage())
                .validFrom(entity.getValidFrom())
                .validTo(entity.getValidTo())
                .active(entity.getActive())
                .build();
    }
}
