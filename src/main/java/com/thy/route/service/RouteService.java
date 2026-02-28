package com.thy.route.service;

import com.thy.route.dto.response.RouteLegResponse;
import com.thy.route.dto.response.RouteResponse;
import com.thy.route.entity.Location;
import com.thy.route.entity.Offer;
import com.thy.route.entity.Transportation;
import com.thy.route.entity.TransportationType;
import com.thy.route.exception.BadRequestException;
import com.thy.route.exception.ResourceNotFoundException;
import com.thy.route.repository.LocationRepository;
import com.thy.route.repository.OfferRepository;
import com.thy.route.repository.TransportationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Route calculation service.
 *
 * A valid route has max 3 legs and exactly 1 FLIGHT:
 *   [optional non-flight] -> [FLIGHT] -> [optional non-flight]
 *
 * Algorithm:
 * 1. Get all transportations operating on the given day
 * 2. Separate into flights and non-flights
 * 3. For each flight, find:
 *    - pre-transfers:  origin → flight.origin  (non-flight, or direct if origin == flight.origin)
 *    - post-transfers: flight.destination → destination (non-flight, or direct if flight.dest == destination)
 * 4. Cartesian product of (pre x flight x post) = all valid routes
 */
@Service
@RequiredArgsConstructor
public class RouteService {

    private final LocationRepository locationRepository;
    private final TransportationRepository transportationRepository;
    private final OfferRepository offerRepository;

    @Cacheable(value = "routes", key = "#originCode + '::' + #destinationCode + '::' + #date")
    public List<RouteResponse> findRoutes(String originCode, String destinationCode, LocalDate date) {
        if (originCode.equalsIgnoreCase(destinationCode)) {
            throw new BadRequestException("Origin and destination cannot be the same");
        }

        Location origin = locationRepository.findByLocationCode(originCode)
                .orElseThrow(() -> new ResourceNotFoundException("Location", "locationCode", originCode));
        Location destination = locationRepository.findByLocationCode(destinationCode)
                .orElseThrow(() -> new ResourceNotFoundException("Location", "locationCode", destinationCode));

        String dayOfWeek = "[" + toDayNumber(date.getDayOfWeek()) + "]";

        List<Transportation> allForDay = transportationRepository.findByOperatingDay(dayOfWeek);

        List<Transportation> flights = allForDay.stream()
                .filter(t -> t.getTransportationType() == TransportationType.FLIGHT)
                .toList();
        List<Transportation> nonFlights = allForDay.stream()
                .filter(t -> t.getTransportationType() != TransportationType.FLIGHT)
                .toList();

        List<RouteResponse> routes = new ArrayList<>();

        for (Transportation flight : flights) {
            Long flightOriginId = flight.getOriginLocation().getId();
            Long flightDestId = flight.getDestinationLocation().getId();

            // Pre-transfers: non-flights from origin to flight's origin
            List<Transportation> preTransfers = nonFlights.stream()
                    .filter(t -> t.getOriginLocation().getId().equals(origin.getId())
                            && t.getDestinationLocation().getId().equals(flightOriginId))
                    .toList();

            // Post-transfers: non-flights from flight's destination to final destination
            List<Transportation> postTransfers = nonFlights.stream()
                    .filter(t -> t.getOriginLocation().getId().equals(flightDestId)
                            && t.getDestinationLocation().getId().equals(destination.getId()))
                    .toList();

            boolean originIsFlight = origin.getId().equals(flightOriginId);
            boolean destIsFlight = destination.getId().equals(flightDestId);

            // Case 1: direct flight (origin == flight.origin AND flight.dest == destination)
            if (originIsFlight && destIsFlight) {
                routes.add(buildRoute(origin, destination, List.of(flight), date));
            }

            // Case 2: flight + post-transfer (origin == flight.origin)
            if (originIsFlight) {
                for (Transportation post : postTransfers) {
                    routes.add(buildRoute(origin, destination, List.of(flight, post), date));
                }
            }

            // Case 3: pre-transfer + flight (flight.dest == destination)
            if (destIsFlight) {
                for (Transportation pre : preTransfers) {
                    routes.add(buildRoute(origin, destination, List.of(pre, flight), date));
                }
            }

            // Case 4: pre-transfer + flight + post-transfer
            for (Transportation pre : preTransfers) {
                for (Transportation post : postTransfers) {
                    routes.add(buildRoute(origin, destination, List.of(pre, flight, post), date));
                }
            }
        }

        return routes;
    }

    private RouteResponse buildRoute(Location origin, Location destination, List<Transportation> legs, LocalDate date) {
        BigDecimal totalPrice = BigDecimal.ZERO;
        BigDecimal totalDiscountedPrice = BigDecimal.ZERO;
        boolean hasOffer = false;

        List<RouteLegResponse> legResponses = new ArrayList<>();
        for (Transportation t : legs) {
            BigDecimal legPrice = t.getPrice() != null ? t.getPrice() : BigDecimal.ZERO;
            BigDecimal discountedPrice = legPrice;
            BigDecimal discountPct = null;
            String offerTitle = null;

            // Find best matching offer for this leg
            List<Offer> matchingOffers = offerRepository.findMatchingOffersForLeg(
                    t.getOriginLocation().getId(),
                    t.getDestinationLocation().getId(),
                    t.getTransportationType(),
                    date);

            if (!matchingOffers.isEmpty()) {
                Offer bestOffer = matchingOffers.stream()
                        .max((a, b) -> a.getDiscountPercentage().compareTo(b.getDiscountPercentage()))
                        .get();
                discountPct = bestOffer.getDiscountPercentage();
                offerTitle = bestOffer.getTitle();
                discountedPrice = legPrice.multiply(
                        BigDecimal.ONE.subtract(discountPct.divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP))
                ).setScale(2, RoundingMode.HALF_UP);
                hasOffer = true;
            }

            totalPrice = totalPrice.add(legPrice);
            totalDiscountedPrice = totalDiscountedPrice.add(discountedPrice);

            legResponses.add(RouteLegResponse.builder()
                    .originLocationCode(t.getOriginLocation().getLocationCode())
                    .originLocationName(t.getOriginLocation().getName())
                    .originLatitude(t.getOriginLocation().getLatitude())
                    .originLongitude(t.getOriginLocation().getLongitude())
                    .destinationLocationCode(t.getDestinationLocation().getLocationCode())
                    .destinationLocationName(t.getDestinationLocation().getName())
                    .destinationLatitude(t.getDestinationLocation().getLatitude())
                    .destinationLongitude(t.getDestinationLocation().getLongitude())
                    .transportationType(t.getTransportationType())
                    .company(t.getCompany())
                    .price(legPrice)
                    .discountedPrice(discountPct != null ? discountedPrice : null)
                    .discountPercentage(discountPct)
                    .offerTitle(offerTitle)
                    .build());
        }

        return RouteResponse.builder()
                .origin(origin.getLocationCode())
                .destination(destination.getLocationCode())
                .legs(legResponses)
                .totalPrice(totalPrice)
                .totalDiscountedPrice(hasOffer ? totalDiscountedPrice : null)
                .hasOffer(hasOffer)
                .build();
    }

    /** Convert Java DayOfWeek (MONDAY=1 ... SUNDAY=7) to our 1-7 format */
    private int toDayNumber(DayOfWeek dow) {
        return dow.getValue(); // already 1=Monday .. 7=Sunday
    }
}
