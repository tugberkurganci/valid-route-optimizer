package com.thy.route.dto.response;

import com.thy.route.entity.Location;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LocationResponse {

    private Long id;
    private String name;
    private String country;
    private String city;
    private String locationCode;
    private Double latitude;
    private Double longitude;

    public static LocationResponse from(Location entity) {
        return LocationResponse.builder()
                .id(entity.getId())
                .name(entity.getName())
                .country(entity.getCountry())
                .city(entity.getCity())
                .locationCode(entity.getLocationCode())
                .latitude(entity.getLatitude())
                .longitude(entity.getLongitude())
                .build();
    }
}
