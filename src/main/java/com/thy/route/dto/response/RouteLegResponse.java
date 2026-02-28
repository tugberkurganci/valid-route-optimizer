package com.thy.route.dto.response;

import com.thy.route.entity.TransportationType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RouteLegResponse implements Serializable {

    private String originLocationCode;
    private String originLocationName;
    private Double originLatitude;
    private Double originLongitude;
    private String destinationLocationCode;
    private String destinationLocationName;
    private Double destinationLatitude;
    private Double destinationLongitude;
    private TransportationType transportationType;
    private String company;
    private BigDecimal price;
    private BigDecimal discountedPrice;
    private BigDecimal discountPercentage;
    private String offerTitle;
}
