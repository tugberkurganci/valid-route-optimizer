package com.thy.route.service;

import com.thy.route.dto.response.RouteLegResponse;
import com.thy.route.dto.response.RouteResponse;
import com.thy.route.entity.Location;
import com.thy.route.entity.Transportation;
import com.thy.route.entity.TransportationType;
import com.thy.route.exception.BadRequestException;
import com.thy.route.exception.ResourceNotFoundException;
import com.thy.route.repository.LocationRepository;
import com.thy.route.repository.TransportationRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RouteServiceTest {

    @Mock
    private LocationRepository locationRepository;

    @Mock
    private TransportationRepository transportationRepository;

    @InjectMocks
    private RouteService routeService;

    // ---- Monday = 1 ----
    private static final LocalDate MONDAY = LocalDate.of(2026, 2, 23);
    // ---- Tuesday = 2 ----
    private static final LocalDate TUESDAY = LocalDate.of(2026, 2, 24);

    // ------------------------------------------------------------------ //
    //  Helper builders
    // ------------------------------------------------------------------ //

    private static Location buildLocation(Long id, String code, String name, String city, String country) {
        return Location.builder()
                .id(id)
                .locationCode(code)
                .name(name)
                .city(city)
                .country(country)
                .build();
    }

    private static Transportation buildTransportation(Long id,
                                                      Location origin,
                                                      Location destination,
                                                      TransportationType type,
                                                      List<Integer> operatingDays) {
        return Transportation.builder()
                .id(id)
                .originLocation(origin)
                .destinationLocation(destination)
                .transportationType(type)
                .operatingDays(operatingDays)
                .build();
    }

    // ---- Reusable locations ---- //

    private static final Location IST_AIRPORT = buildLocation(1L, "IST", "Istanbul Airport", "Istanbul", "Turkey");
    private static final Location ESB_AIRPORT = buildLocation(2L, "ESB", "Esenboga Airport", "Ankara", "Turkey");
    private static final Location AYT_AIRPORT = buildLocation(3L, "AYT", "Antalya Airport", "Antalya", "Turkey");
    private static final Location ISTANBUL_CITY = buildLocation(4L, "IST_CITY", "Istanbul City Center", "Istanbul", "Turkey");
    private static final Location ANKARA_CITY = buildLocation(5L, "ANK_CITY", "Ankara City Center", "Ankara", "Turkey");
    private static final Location ANTALYA_CITY = buildLocation(6L, "ANT_CITY", "Antalya City Center", "Antalya", "Turkey");

    // ------------------------------------------------------------------ //
    //  Stub helpers
    // ------------------------------------------------------------------ //

    private void stubLocations(String originCode, Location origin, String destCode, Location destination) {
        when(locationRepository.findByLocationCode(originCode)).thenReturn(Optional.of(origin));
        when(locationRepository.findByLocationCode(destCode)).thenReturn(Optional.of(destination));
    }

    private void stubTransportationsForDay(int day, List<Transportation> transportations) {
        when(transportationRepository.findByOperatingDay("[" + day + "]")).thenReturn(transportations);
    }

    // ------------------------------------------------------------------ //
    //  Assertion helpers
    // ------------------------------------------------------------------ //

    private static void assertLeg(RouteLegResponse leg,
                                  String originCode,
                                  String destCode,
                                  TransportationType type) {
        assertThat(leg.getOriginLocationCode()).isEqualTo(originCode);
        assertThat(leg.getDestinationLocationCode()).isEqualTo(destCode);
        assertThat(leg.getTransportationType()).isEqualTo(type);
    }

    // ================================================================== //
    //  Test cases
    // ================================================================== //

    @Nested
    @DisplayName("Input validation")
    class ValidationTests {

        @Test
        @DisplayName("Same origin and destination throws BadRequestException")
        void sameOriginAndDestination_throwsBadRequest() {
            assertThatThrownBy(() -> routeService.findRoutes("IST", "IST", MONDAY))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("Origin and destination cannot be the same");

            verifyNoInteractions(locationRepository, transportationRepository);
        }

        @Test
        @DisplayName("Same origin and destination (case-insensitive) throws BadRequestException")
        void sameOriginAndDestinationCaseInsensitive_throwsBadRequest() {
            assertThatThrownBy(() -> routeService.findRoutes("ist", "IST", MONDAY))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("Origin and destination cannot be the same");

            verifyNoInteractions(locationRepository, transportationRepository);
        }

        @Test
        @DisplayName("Unknown origin location code throws ResourceNotFoundException")
        void unknownOriginCode_throwsResourceNotFound() {
            when(locationRepository.findByLocationCode("UNKNOWN")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> routeService.findRoutes("UNKNOWN", "ESB", MONDAY))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("UNKNOWN");
        }

        @Test
        @DisplayName("Unknown destination location code throws ResourceNotFoundException")
        void unknownDestinationCode_throwsResourceNotFound() {
            when(locationRepository.findByLocationCode("IST")).thenReturn(Optional.of(IST_AIRPORT));
            when(locationRepository.findByLocationCode("UNKNOWN")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> routeService.findRoutes("IST", "UNKNOWN", MONDAY))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("UNKNOWN");
        }
    }

    @Nested
    @DisplayName("Direct flight only (airport to airport)")
    class DirectFlightTests {

        @Test
        @DisplayName("Single direct flight returns one route with one leg")
        void directFlight_returnsSingleRoute() {
            stubLocations("IST", IST_AIRPORT, "ESB", ESB_AIRPORT);

            Transportation flight = buildTransportation(1L, IST_AIRPORT, ESB_AIRPORT,
                    TransportationType.FLIGHT, List.of(1, 2, 3, 4, 5));
            stubTransportationsForDay(1, List.of(flight));

            List<RouteResponse> routes = routeService.findRoutes("IST", "ESB", MONDAY);

            assertThat(routes).hasSize(1);
            RouteResponse route = routes.get(0);
            assertThat(route.getOrigin()).isEqualTo("IST");
            assertThat(route.getDestination()).isEqualTo("ESB");
            assertThat(route.getLegs()).hasSize(1);
            assertLeg(route.getLegs().get(0), "IST", "ESB", TransportationType.FLIGHT);
        }

        @Test
        @DisplayName("Multiple direct flights return multiple single-leg routes")
        void multipleDirectFlights_returnsMultipleRoutes() {
            stubLocations("IST", IST_AIRPORT, "ESB", ESB_AIRPORT);

            Transportation flight1 = buildTransportation(1L, IST_AIRPORT, ESB_AIRPORT,
                    TransportationType.FLIGHT, List.of(1));
            Transportation flight2 = buildTransportation(2L, IST_AIRPORT, ESB_AIRPORT,
                    TransportationType.FLIGHT, List.of(1));
            stubTransportationsForDay(1, List.of(flight1, flight2));

            List<RouteResponse> routes = routeService.findRoutes("IST", "ESB", MONDAY);

            assertThat(routes).hasSize(2);
            routes.forEach(r -> {
                assertThat(r.getLegs()).hasSize(1);
                assertLeg(r.getLegs().get(0), "IST", "ESB", TransportationType.FLIGHT);
            });
        }
    }

    @Nested
    @DisplayName("Pre-transfer + flight (city to airport to airport)")
    class PreTransferTests {

        @Test
        @DisplayName("Bus to airport then flight returns one route with two legs")
        void preTransferPlusFlight_returnsTwoLegRoute() {
            stubLocations("IST_CITY", ISTANBUL_CITY, "ESB", ESB_AIRPORT);

            Transportation bus = buildTransportation(1L, ISTANBUL_CITY, IST_AIRPORT,
                    TransportationType.BUS, List.of(1));
            Transportation flight = buildTransportation(2L, IST_AIRPORT, ESB_AIRPORT,
                    TransportationType.FLIGHT, List.of(1));
            stubTransportationsForDay(1, List.of(bus, flight));

            List<RouteResponse> routes = routeService.findRoutes("IST_CITY", "ESB", MONDAY);

            assertThat(routes).hasSize(1);
            RouteResponse route = routes.get(0);
            assertThat(route.getOrigin()).isEqualTo("IST_CITY");
            assertThat(route.getDestination()).isEqualTo("ESB");
            assertThat(route.getLegs()).hasSize(2);
            assertLeg(route.getLegs().get(0), "IST_CITY", "IST", TransportationType.BUS);
            assertLeg(route.getLegs().get(1), "IST", "ESB", TransportationType.FLIGHT);
        }

        @Test
        @DisplayName("Subway pre-transfer type is preserved in response")
        void subwayPreTransfer_preservesType() {
            stubLocations("IST_CITY", ISTANBUL_CITY, "ESB", ESB_AIRPORT);

            Transportation subway = buildTransportation(1L, ISTANBUL_CITY, IST_AIRPORT,
                    TransportationType.SUBWAY, List.of(1));
            Transportation flight = buildTransportation(2L, IST_AIRPORT, ESB_AIRPORT,
                    TransportationType.FLIGHT, List.of(1));
            stubTransportationsForDay(1, List.of(subway, flight));

            List<RouteResponse> routes = routeService.findRoutes("IST_CITY", "ESB", MONDAY);

            assertThat(routes).hasSize(1);
            assertLeg(routes.get(0).getLegs().get(0), "IST_CITY", "IST", TransportationType.SUBWAY);
        }
    }

    @Nested
    @DisplayName("Flight + post-transfer (airport to airport to city)")
    class PostTransferTests {

        @Test
        @DisplayName("Flight then bus to city returns one route with two legs")
        void flightPlusPostTransfer_returnsTwoLegRoute() {
            stubLocations("IST", IST_AIRPORT, "ANK_CITY", ANKARA_CITY);

            Transportation flight = buildTransportation(1L, IST_AIRPORT, ESB_AIRPORT,
                    TransportationType.FLIGHT, List.of(1));
            Transportation bus = buildTransportation(2L, ESB_AIRPORT, ANKARA_CITY,
                    TransportationType.BUS, List.of(1));
            stubTransportationsForDay(1, List.of(flight, bus));

            List<RouteResponse> routes = routeService.findRoutes("IST", "ANK_CITY", MONDAY);

            assertThat(routes).hasSize(1);
            RouteResponse route = routes.get(0);
            assertThat(route.getOrigin()).isEqualTo("IST");
            assertThat(route.getDestination()).isEqualTo("ANK_CITY");
            assertThat(route.getLegs()).hasSize(2);
            assertLeg(route.getLegs().get(0), "IST", "ESB", TransportationType.FLIGHT);
            assertLeg(route.getLegs().get(1), "ESB", "ANK_CITY", TransportationType.BUS);
        }

        @Test
        @DisplayName("Uber post-transfer type is preserved in response")
        void uberPostTransfer_preservesType() {
            stubLocations("IST", IST_AIRPORT, "ANK_CITY", ANKARA_CITY);

            Transportation flight = buildTransportation(1L, IST_AIRPORT, ESB_AIRPORT,
                    TransportationType.FLIGHT, List.of(1));
            Transportation uber = buildTransportation(2L, ESB_AIRPORT, ANKARA_CITY,
                    TransportationType.UBER, List.of(1));
            stubTransportationsForDay(1, List.of(flight, uber));

            List<RouteResponse> routes = routeService.findRoutes("IST", "ANK_CITY", MONDAY);

            assertThat(routes).hasSize(1);
            assertLeg(routes.get(0).getLegs().get(1), "ESB", "ANK_CITY", TransportationType.UBER);
        }
    }

    @Nested
    @DisplayName("Full 3-leg route (city to airport to airport to city)")
    class FullRouteTests {

        @Test
        @DisplayName("Pre-transfer + flight + post-transfer returns one route with three legs")
        void fullThreeLegRoute_returnsThreeLegs() {
            stubLocations("IST_CITY", ISTANBUL_CITY, "ANK_CITY", ANKARA_CITY);

            Transportation preBus = buildTransportation(1L, ISTANBUL_CITY, IST_AIRPORT,
                    TransportationType.BUS, List.of(1));
            Transportation flight = buildTransportation(2L, IST_AIRPORT, ESB_AIRPORT,
                    TransportationType.FLIGHT, List.of(1));
            Transportation postBus = buildTransportation(3L, ESB_AIRPORT, ANKARA_CITY,
                    TransportationType.BUS, List.of(1));
            stubTransportationsForDay(1, List.of(preBus, flight, postBus));

            List<RouteResponse> routes = routeService.findRoutes("IST_CITY", "ANK_CITY", MONDAY);

            assertThat(routes).hasSize(1);
            RouteResponse route = routes.get(0);
            assertThat(route.getOrigin()).isEqualTo("IST_CITY");
            assertThat(route.getDestination()).isEqualTo("ANK_CITY");
            assertThat(route.getLegs()).hasSize(3);
            assertLeg(route.getLegs().get(0), "IST_CITY", "IST", TransportationType.BUS);
            assertLeg(route.getLegs().get(1), "IST", "ESB", TransportationType.FLIGHT);
            assertLeg(route.getLegs().get(2), "ESB", "ANK_CITY", TransportationType.BUS);
        }

        @Test
        @DisplayName("Leg origin/destination names are set correctly in response")
        void fullRoute_setsLocationNames() {
            stubLocations("IST_CITY", ISTANBUL_CITY, "ANK_CITY", ANKARA_CITY);

            Transportation preBus = buildTransportation(1L, ISTANBUL_CITY, IST_AIRPORT,
                    TransportationType.BUS, List.of(1));
            Transportation flight = buildTransportation(2L, IST_AIRPORT, ESB_AIRPORT,
                    TransportationType.FLIGHT, List.of(1));
            Transportation postBus = buildTransportation(3L, ESB_AIRPORT, ANKARA_CITY,
                    TransportationType.BUS, List.of(1));
            stubTransportationsForDay(1, List.of(preBus, flight, postBus));

            List<RouteResponse> routes = routeService.findRoutes("IST_CITY", "ANK_CITY", MONDAY);

            RouteLegResponse firstLeg = routes.get(0).getLegs().get(0);
            assertThat(firstLeg.getOriginLocationName()).isEqualTo("Istanbul City Center");
            assertThat(firstLeg.getDestinationLocationName()).isEqualTo("Istanbul Airport");

            RouteLegResponse flightLeg = routes.get(0).getLegs().get(1);
            assertThat(flightLeg.getOriginLocationName()).isEqualTo("Istanbul Airport");
            assertThat(flightLeg.getDestinationLocationName()).isEqualTo("Esenboga Airport");

            RouteLegResponse lastLeg = routes.get(0).getLegs().get(2);
            assertThat(lastLeg.getOriginLocationName()).isEqualTo("Esenboga Airport");
            assertThat(lastLeg.getDestinationLocationName()).isEqualTo("Ankara City Center");
        }
    }

    @Nested
    @DisplayName("Cartesian product (multiple routes)")
    class CartesianProductTests {

        @Test
        @DisplayName("2 pre-transfers x 1 flight x 2 post-transfers yields 4 three-leg routes (plus additional 2-leg combos)")
        void cartesianProduct_generatesAllCombinations() {
            stubLocations("IST_CITY", ISTANBUL_CITY, "ANK_CITY", ANKARA_CITY);

            Transportation preBus = buildTransportation(1L, ISTANBUL_CITY, IST_AIRPORT,
                    TransportationType.BUS, List.of(1));
            Transportation preSubway = buildTransportation(2L, ISTANBUL_CITY, IST_AIRPORT,
                    TransportationType.SUBWAY, List.of(1));
            Transportation flight = buildTransportation(3L, IST_AIRPORT, ESB_AIRPORT,
                    TransportationType.FLIGHT, List.of(1));
            Transportation postBus = buildTransportation(4L, ESB_AIRPORT, ANKARA_CITY,
                    TransportationType.BUS, List.of(1));
            Transportation postUber = buildTransportation(5L, ESB_AIRPORT, ANKARA_CITY,
                    TransportationType.UBER, List.of(1));
            stubTransportationsForDay(1, List.of(preBus, preSubway, flight, postBus, postUber));

            List<RouteResponse> routes = routeService.findRoutes("IST_CITY", "ANK_CITY", MONDAY);

            // The algorithm produces:
            //   Case 1 (direct): origin != flightOrigin, so 0
            //   Case 2 (flight + post): origin != flightOrigin, so 0
            //   Case 3 (pre + flight): dest != flightDest, so 0
            //   Case 4 (pre + flight + post): 2 pre x 2 post = 4 three-leg routes
            assertThat(routes).hasSize(4);

            // All routes should have 3 legs
            assertThat(routes).allSatisfy(r -> assertThat(r.getLegs()).hasSize(3));

            // Verify the flight is always the middle leg
            routes.forEach(r ->
                    assertLeg(r.getLegs().get(1), "IST", "ESB", TransportationType.FLIGHT));

            // Check all pre-transfer types appear
            List<TransportationType> preTypes = routes.stream()
                    .map(r -> r.getLegs().get(0).getTransportationType())
                    .toList();
            assertThat(preTypes).containsExactlyInAnyOrder(
                    TransportationType.BUS, TransportationType.BUS,
                    TransportationType.SUBWAY, TransportationType.SUBWAY);

            // Check all post-transfer types appear
            List<TransportationType> postTypes = routes.stream()
                    .map(r -> r.getLegs().get(2).getTransportationType())
                    .toList();
            assertThat(postTypes).containsExactlyInAnyOrder(
                    TransportationType.BUS, TransportationType.UBER,
                    TransportationType.BUS, TransportationType.UBER);
        }

        @Test
        @DisplayName("2 flights between same airports yield independent route sets")
        void multipleFlights_eachProducesRoutes() {
            stubLocations("IST", IST_AIRPORT, "ESB", ESB_AIRPORT);

            Transportation flight1 = buildTransportation(1L, IST_AIRPORT, ESB_AIRPORT,
                    TransportationType.FLIGHT, List.of(1));
            Transportation flight2 = buildTransportation(2L, IST_AIRPORT, ESB_AIRPORT,
                    TransportationType.FLIGHT, List.of(1));
            stubTransportationsForDay(1, List.of(flight1, flight2));

            List<RouteResponse> routes = routeService.findRoutes("IST", "ESB", MONDAY);

            // Each flight produces 1 direct route = 2 total
            assertThat(routes).hasSize(2);
        }

        @Test
        @DisplayName("Mixed scenario: airport origin with post-transfer + pre-transfer with airport dest produces all combinations")
        void mixedScenario_directAndTransferRoutes() {
            // Origin is IST_AIRPORT, destination is ANK_CITY
            // Flight: IST -> ESB
            // Post-transfer: ESB -> ANK_CITY
            // Since origin IS the flight origin, Case 2 applies: flight + post
            // Since dest is NOT flight dest, Case 1 does not apply
            // No pre-transfers from IST_AIRPORT to IST_AIRPORT needed
            stubLocations("IST", IST_AIRPORT, "ANK_CITY", ANKARA_CITY);

            Transportation flight = buildTransportation(1L, IST_AIRPORT, ESB_AIRPORT,
                    TransportationType.FLIGHT, List.of(1));
            Transportation postBus = buildTransportation(2L, ESB_AIRPORT, ANKARA_CITY,
                    TransportationType.BUS, List.of(1));
            Transportation postUber = buildTransportation(3L, ESB_AIRPORT, ANKARA_CITY,
                    TransportationType.UBER, List.of(1));
            stubTransportationsForDay(1, List.of(flight, postBus, postUber));

            List<RouteResponse> routes = routeService.findRoutes("IST", "ANK_CITY", MONDAY);

            // Case 2 (origin == flightOrigin): 2 post-transfers = 2 routes
            assertThat(routes).hasSize(2);
            routes.forEach(r -> {
                assertThat(r.getLegs()).hasSize(2);
                assertLeg(r.getLegs().get(0), "IST", "ESB", TransportationType.FLIGHT);
            });
        }
    }

    @Nested
    @DisplayName("No routes found")
    class NoRouteTests {

        @Test
        @DisplayName("No flights at all returns empty list")
        void noFlights_returnsEmptyList() {
            stubLocations("IST", IST_AIRPORT, "ESB", ESB_AIRPORT);
            stubTransportationsForDay(1, List.of());

            List<RouteResponse> routes = routeService.findRoutes("IST", "ESB", MONDAY);

            assertThat(routes).isEmpty();
        }

        @Test
        @DisplayName("Flights exist but none connect origin to destination returns empty")
        void noConnectingFlights_returnsEmptyList() {
            stubLocations("IST", IST_AIRPORT, "ESB", ESB_AIRPORT);

            // Flight goes AYT -> ESB, not from IST
            Transportation unrelatedFlight = buildTransportation(1L, AYT_AIRPORT, ESB_AIRPORT,
                    TransportationType.FLIGHT, List.of(1));
            stubTransportationsForDay(1, List.of(unrelatedFlight));

            List<RouteResponse> routes = routeService.findRoutes("IST", "ESB", MONDAY);

            // Origin (IST) != flightOrigin (AYT), so no direct or post-transfer routes
            // No pre-transfers from IST to AYT exist, so no pre-transfer or 3-leg routes
            assertThat(routes).isEmpty();
        }

        @Test
        @DisplayName("Only non-flight transportations returns empty (no flight leg)")
        void onlyNonFlights_returnsEmptyList() {
            stubLocations("IST_CITY", ISTANBUL_CITY, "ANK_CITY", ANKARA_CITY);

            Transportation bus = buildTransportation(1L, ISTANBUL_CITY, ANKARA_CITY,
                    TransportationType.BUS, List.of(1));
            stubTransportationsForDay(1, List.of(bus));

            List<RouteResponse> routes = routeService.findRoutes("IST_CITY", "ANK_CITY", MONDAY);

            assertThat(routes).isEmpty();
        }

        @Test
        @DisplayName("Flight exists but no connecting transfer from city origin returns empty")
        void flightExistsButNoPreTransfer_returnsEmpty() {
            // Origin is city, flight departs from airport, but no bus/subway connects them
            stubLocations("IST_CITY", ISTANBUL_CITY, "ESB", ESB_AIRPORT);

            Transportation flight = buildTransportation(1L, IST_AIRPORT, ESB_AIRPORT,
                    TransportationType.FLIGHT, List.of(1));
            stubTransportationsForDay(1, List.of(flight));

            List<RouteResponse> routes = routeService.findRoutes("IST_CITY", "ESB", MONDAY);

            // origin (IST_CITY id=4) != flightOrigin (IST id=1), so no Case 1 or 2
            // dest (ESB id=2) == flightDest (ESB id=2), so Case 3 applies but no pre-transfers
            // Case 4: no pre-transfers, so nothing
            assertThat(routes).isEmpty();
        }
    }

    @Nested
    @DisplayName("Day filtering")
    class DayFilteringTests {

        @Test
        @DisplayName("Flight not operating on selected day returns empty")
        void flightNotOnSelectedDay_returnsEmpty() {
            stubLocations("IST", IST_AIRPORT, "ESB", ESB_AIRPORT);

            // Flight operates on Monday(1) only, but we search on Tuesday(2)
            stubTransportationsForDay(2, List.of()); // Nothing returned for Tuesday

            List<RouteResponse> routes = routeService.findRoutes("IST", "ESB", TUESDAY);

            assertThat(routes).isEmpty();
        }

        @Test
        @DisplayName("Pre-transfer not operating on selected day excludes that combination")
        void preTransferNotOnDay_excludesThatCombination() {
            stubLocations("IST_CITY", ISTANBUL_CITY, "ESB", ESB_AIRPORT);

            // Flight operates on Tuesday, but bus does NOT (repo won't return it)
            Transportation flight = buildTransportation(1L, IST_AIRPORT, ESB_AIRPORT,
                    TransportationType.FLIGHT, List.of(1, 2));
            // Bus only on Monday -- so for Tuesday query, repo will NOT include it
            stubTransportationsForDay(2, List.of(flight));

            List<RouteResponse> routes = routeService.findRoutes("IST_CITY", "ESB", TUESDAY);

            // No pre-transfer available for Tuesday, and origin != flightOrigin
            assertThat(routes).isEmpty();
        }

        @Test
        @DisplayName("Post-transfer not operating on selected day excludes that combination")
        void postTransferNotOnDay_excludesThatCombination() {
            stubLocations("IST", IST_AIRPORT, "ANK_CITY", ANKARA_CITY);

            Transportation flight = buildTransportation(1L, IST_AIRPORT, ESB_AIRPORT,
                    TransportationType.FLIGHT, List.of(2));
            // Post-transfer bus only on Monday -- not returned for Tuesday query
            stubTransportationsForDay(2, List.of(flight));

            List<RouteResponse> routes = routeService.findRoutes("IST", "ANK_CITY", TUESDAY);

            // origin == flightOrigin, so Case 2 would apply, but no post-transfers
            // dest != flightDest, so Case 1 does not apply
            assertThat(routes).isEmpty();
        }

        @Test
        @DisplayName("Only transportations operating on selected day are used")
        void onlyDayMatchingTransportations_areUsed() {
            stubLocations("IST_CITY", ISTANBUL_CITY, "ANK_CITY", ANKARA_CITY);

            // On Tuesday: only subway pre-transfer operates (not bus)
            Transportation subway = buildTransportation(1L, ISTANBUL_CITY, IST_AIRPORT,
                    TransportationType.SUBWAY, List.of(2));
            Transportation flight = buildTransportation(2L, IST_AIRPORT, ESB_AIRPORT,
                    TransportationType.FLIGHT, List.of(2));
            Transportation postBus = buildTransportation(3L, ESB_AIRPORT, ANKARA_CITY,
                    TransportationType.BUS, List.of(2));
            // Bus pre-transfer only on Monday -- not returned by repo for Tuesday
            stubTransportationsForDay(2, List.of(subway, flight, postBus));

            List<RouteResponse> routes = routeService.findRoutes("IST_CITY", "ANK_CITY", TUESDAY);

            // Only 1 pre (subway) x 1 flight x 1 post (bus) = 1 three-leg route
            assertThat(routes).hasSize(1);
            assertLeg(routes.get(0).getLegs().get(0), "IST_CITY", "IST", TransportationType.SUBWAY);
        }

        @Test
        @DisplayName("Day number is correctly derived from date (Monday=1, Sunday=7)")
        void dayNumberDerivation_isCorrect() {
            stubLocations("IST", IST_AIRPORT, "ESB", ESB_AIRPORT);

            Transportation flight = buildTransportation(1L, IST_AIRPORT, ESB_AIRPORT,
                    TransportationType.FLIGHT, List.of(7)); // Sunday only

            // 2026-03-01 is a Sunday
            LocalDate sunday = LocalDate.of(2026, 3, 1);
            stubTransportationsForDay(7, List.of(flight));

            List<RouteResponse> routes = routeService.findRoutes("IST", "ESB", sunday);

            assertThat(routes).hasSize(1);
        }
    }

    @Nested
    @DisplayName("Edge cases")
    class EdgeCaseTests {

        @Test
        @DisplayName("Flight irrelevant to origin and destination is ignored")
        void irrelevantFlight_isIgnored() {
            stubLocations("IST", IST_AIRPORT, "ESB", ESB_AIRPORT);

            // This flight goes from AYT to some other place, irrelevant
            Transportation irrelevantFlight = buildTransportation(1L, AYT_AIRPORT, ANTALYA_CITY,
                    TransportationType.FLIGHT, List.of(1));
            Transportation relevantFlight = buildTransportation(2L, IST_AIRPORT, ESB_AIRPORT,
                    TransportationType.FLIGHT, List.of(1));
            stubTransportationsForDay(1, List.of(irrelevantFlight, relevantFlight));

            List<RouteResponse> routes = routeService.findRoutes("IST", "ESB", MONDAY);

            assertThat(routes).hasSize(1);
            assertLeg(routes.get(0).getLegs().get(0), "IST", "ESB", TransportationType.FLIGHT);
        }

        @Test
        @DisplayName("Non-flight from origin directly to destination is not a valid route")
        void directNonFlight_notValid() {
            stubLocations("IST_CITY", ISTANBUL_CITY, "ANK_CITY", ANKARA_CITY);

            // Only a direct bus, no flight
            Transportation directBus = buildTransportation(1L, ISTANBUL_CITY, ANKARA_CITY,
                    TransportationType.BUS, List.of(1));
            stubTransportationsForDay(1, List.of(directBus));

            List<RouteResponse> routes = routeService.findRoutes("IST_CITY", "ANK_CITY", MONDAY);

            assertThat(routes).isEmpty();
        }

        @Test
        @DisplayName("Non-flight connecting to flight connecting to another flight is not a valid 3-leg route")
        void twoFlightsNotAllowed_onlyOneFlightPerRoute() {
            stubLocations("IST_CITY", ISTANBUL_CITY, "AYT", AYT_AIRPORT);

            Transportation preBus = buildTransportation(1L, ISTANBUL_CITY, IST_AIRPORT,
                    TransportationType.BUS, List.of(1));
            Transportation flight1 = buildTransportation(2L, IST_AIRPORT, ESB_AIRPORT,
                    TransportationType.FLIGHT, List.of(1));
            Transportation flight2 = buildTransportation(3L, ESB_AIRPORT, AYT_AIRPORT,
                    TransportationType.FLIGHT, List.of(1));
            stubTransportationsForDay(1, List.of(preBus, flight1, flight2));

            List<RouteResponse> routes = routeService.findRoutes("IST_CITY", "AYT", MONDAY);

            // flight2 (ESB->AYT) as the "main" flight: pre-transfers from IST_CITY to ESB? None.
            // flight1 (IST->ESB): pre-transfers from IST_CITY to IST? preBus. Post-transfers from ESB to AYT? None (flight2 is flight, not non-flight).
            // Result: no route connects IST_CITY through to AYT via these combinations
            assertThat(routes).isEmpty();
        }

        @Test
        @DisplayName("Repository is called with correct day number")
        void repositoryCalledWithCorrectDay() {
            stubLocations("IST", IST_AIRPORT, "ESB", ESB_AIRPORT);
            stubTransportationsForDay(1, List.of());

            routeService.findRoutes("IST", "ESB", MONDAY);

            verify(transportationRepository).findByOperatingDay("[1]");
        }

        @Test
        @DisplayName("Locations are looked up exactly once each")
        void locationsLookedUpOnceEach() {
            stubLocations("IST", IST_AIRPORT, "ESB", ESB_AIRPORT);
            stubTransportationsForDay(1, List.of());

            routeService.findRoutes("IST", "ESB", MONDAY);

            verify(locationRepository).findByLocationCode("IST");
            verify(locationRepository).findByLocationCode("ESB");
            verifyNoMoreInteractions(locationRepository);
        }
    }
}
