package com.thy.route.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RouteResponse implements Serializable {

    private String origin;
    private String destination;
    private List<RouteLegResponse> legs;
    private BigDecimal totalPrice;
    private BigDecimal totalDiscountedPrice;
    private boolean hasOffer;
}
