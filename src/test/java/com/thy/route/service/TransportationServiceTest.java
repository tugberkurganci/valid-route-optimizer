package com.thy.route.service;

import com.thy.route.dto.request.TransportationRequest;
import com.thy.route.dto.response.TransportationResponse;
import com.thy.route.entity.Location;
import com.thy.route.entity.Transportation;
import com.thy.route.entity.TransportationType;
import com.thy.route.exception.DuplicateResourceException;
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

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransportationServiceTest {

    @Mock
    private TransportationRepository transportationRepository;

    @Mock
    private LocationRepository locationRepository;

    @InjectMocks
    private TransportationService transportationService;

    private Location buildLocation(Long id, String code, String name) {
        return Location.builder()
                .id(id)
                .locationCode(code)
                .name(name)
                .country("Turkey")
                .city(name)
                .build();
    }

    private Transportation buildTransportation(Long id, Location origin, Location destination,
                                                TransportationType type, String company, BigDecimal price) {
        return Transportation.builder()
                .id(id)
                .originLocation(origin)
                .destinationLocation(destination)
                .transportationType(type)
                .company(company)
                .price(price)
                .operatingDays(List.of(1, 2, 3, 4, 5))
                .build();
    }

    private TransportationRequest buildRequest(Long originId, Long destinationId,
                                                TransportationType type, String company, BigDecimal price) {
        return TransportationRequest.builder()
                .originLocationId(originId)
                .destinationLocationId(destinationId)
                .transportationType(type)
                .company(company)
                .price(price)
                .operatingDays(List.of(1, 2, 3, 4, 5))
                .build();
    }

    @Nested
    @DisplayName("Duplicate Validation")
    class DuplicateValidation {

        @Test
        @DisplayName("Same route+type but different company → allowed")
        void create_sameRouteAndType_differentCompany_success() {
            Location origin = buildLocation(1L, "IST", "Istanbul Airport");
            Location destination = buildLocation(2L, "ANK", "Ankara");
            TransportationRequest request = buildRequest(1L, 2L, TransportationType.BUS, "Ahmet Turizm", new BigDecimal("50.00"));

            when(locationRepository.findById(1L)).thenReturn(Optional.of(origin));
            when(locationRepository.findById(2L)).thenReturn(Optional.of(destination));
            when(transportationRepository.existsByOriginLocationIdAndDestinationLocationIdAndTransportationTypeAndCompany(
                    1L, 2L, TransportationType.BUS, "Ahmet Turizm")).thenReturn(false);
            when(transportationRepository.save(any(Transportation.class))).thenAnswer(inv -> {
                Transportation t = inv.getArgument(0);
                t.setId(10L);
                return t;
            });

            TransportationResponse response = transportationService.create(request);

            assertThat(response).isNotNull();
            assertThat(response.getCompany()).isEqualTo("Ahmet Turizm");
            verify(transportationRepository).save(any(Transportation.class));
        }

        @Test
        @DisplayName("Same route+type+company → throws DuplicateResourceException")
        void create_sameRouteTypeAndCompany_throwsDuplicate() {
            Location origin = buildLocation(1L, "IST", "Istanbul Airport");
            Location destination = buildLocation(2L, "ANK", "Ankara");
            TransportationRequest request = buildRequest(1L, 2L, TransportationType.BUS, "Ulusoy", new BigDecimal("45.00"));

            when(locationRepository.findById(1L)).thenReturn(Optional.of(origin));
            when(locationRepository.findById(2L)).thenReturn(Optional.of(destination));
            when(transportationRepository.existsByOriginLocationIdAndDestinationLocationIdAndTransportationTypeAndCompany(
                    1L, 2L, TransportationType.BUS, "Ulusoy")).thenReturn(true);

            assertThatThrownBy(() -> transportationService.create(request))
                    .isInstanceOf(DuplicateResourceException.class)
                    .hasMessageContaining("origin-destination-type-company");

            verify(transportationRepository, never()).save(any());
        }

        @Test
        @DisplayName("Update to same route+type+company of another record → throws DuplicateResourceException")
        void update_duplicateWithAnotherRecord_throwsDuplicate() {
            Long existingId = 5L;
            Location origin = buildLocation(1L, "IST", "Istanbul Airport");
            Location destination = buildLocation(2L, "ANK", "Ankara");
            Transportation existing = buildTransportation(existingId, origin, destination, TransportationType.BUS, "Metro Turizm", new BigDecimal("40.00"));
            TransportationRequest request = buildRequest(1L, 2L, TransportationType.BUS, "Ulusoy", new BigDecimal("55.00"));

            when(transportationRepository.findById(existingId)).thenReturn(Optional.of(existing));
            when(locationRepository.findById(1L)).thenReturn(Optional.of(origin));
            when(locationRepository.findById(2L)).thenReturn(Optional.of(destination));
            when(transportationRepository.existsByOriginLocationIdAndDestinationLocationIdAndTransportationTypeAndCompanyAndIdNot(
                    1L, 2L, TransportationType.BUS, "Ulusoy", existingId)).thenReturn(true);

            assertThatThrownBy(() -> transportationService.update(existingId, request))
                    .isInstanceOf(DuplicateResourceException.class)
                    .hasMessageContaining("origin-destination-type-company");

            verify(transportationRepository, never()).save(any());
        }

        @Test
        @DisplayName("Update own record with same company → allowed (not a duplicate of itself)")
        void update_sameRecord_allowed() {
            Long existingId = 5L;
            Location origin = buildLocation(1L, "IST", "Istanbul Airport");
            Location destination = buildLocation(2L, "ANK", "Ankara");
            Transportation existing = buildTransportation(existingId, origin, destination, TransportationType.BUS, "Ulusoy", new BigDecimal("40.00"));
            TransportationRequest request = buildRequest(1L, 2L, TransportationType.BUS, "Ulusoy", new BigDecimal("60.00"));

            when(transportationRepository.findById(existingId)).thenReturn(Optional.of(existing));
            when(locationRepository.findById(1L)).thenReturn(Optional.of(origin));
            when(locationRepository.findById(2L)).thenReturn(Optional.of(destination));
            when(transportationRepository.existsByOriginLocationIdAndDestinationLocationIdAndTransportationTypeAndCompanyAndIdNot(
                    1L, 2L, TransportationType.BUS, "Ulusoy", existingId)).thenReturn(false);
            when(transportationRepository.save(any(Transportation.class))).thenAnswer(inv -> inv.getArgument(0));

            TransportationResponse response = transportationService.update(existingId, request);

            assertThat(response).isNotNull();
            assertThat(response.getPrice()).isEqualByComparingTo(new BigDecimal("60.00"));
            verify(transportationRepository).save(any(Transportation.class));
        }
    }

    @Nested
    @DisplayName("CRUD Operations")
    class CrudOperations {

        @Test
        @DisplayName("Create transportation with company and price")
        void create_withCompanyAndPrice_success() {
            Location origin = buildLocation(1L, "CCIST", "Istanbul City Center");
            Location destination = buildLocation(2L, "IST", "Istanbul Airport");
            TransportationRequest request = buildRequest(1L, 2L, TransportationType.UBER, "City Rides", new BigDecimal("35.00"));

            when(locationRepository.findById(1L)).thenReturn(Optional.of(origin));
            when(locationRepository.findById(2L)).thenReturn(Optional.of(destination));
            when(transportationRepository.existsByOriginLocationIdAndDestinationLocationIdAndTransportationTypeAndCompany(
                    1L, 2L, TransportationType.UBER, "City Rides")).thenReturn(false);
            when(transportationRepository.save(any(Transportation.class))).thenAnswer(inv -> {
                Transportation t = inv.getArgument(0);
                t.setId(1L);
                return t;
            });

            TransportationResponse response = transportationService.create(request);

            assertThat(response.getCompany()).isEqualTo("City Rides");
            assertThat(response.getPrice()).isEqualByComparingTo(new BigDecimal("35.00"));
            assertThat(response.getTransportationType()).isEqualTo(TransportationType.UBER);
        }

        @Test
        @DisplayName("Create with non-existent origin location → throws ResourceNotFoundException")
        void create_originNotFound_throws() {
            TransportationRequest request = buildRequest(999L, 2L, TransportationType.BUS, "Test Co", new BigDecimal("10.00"));

            when(locationRepository.findById(999L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> transportationService.create(request))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Location");
        }

        @Test
        @DisplayName("Delete non-existent transportation → throws ResourceNotFoundException")
        void delete_notFound_throws() {
            when(transportationRepository.existsById(999L)).thenReturn(false);

            assertThatThrownBy(() -> transportationService.delete(999L))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Transportation");
        }

        @Test
        @DisplayName("Delete existing transportation → success")
        void delete_existing_success() {
            when(transportationRepository.existsById(1L)).thenReturn(true);

            transportationService.delete(1L);

            verify(transportationRepository).deleteById(1L);
        }
    }
}
