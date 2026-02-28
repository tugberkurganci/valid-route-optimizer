package com.thy.route.service;

import com.thy.route.dto.request.TransportationRequest;
import com.thy.route.dto.response.TransportationResponse;
import com.thy.route.entity.Location;
import com.thy.route.entity.Transportation;
import com.thy.route.exception.DuplicateResourceException;
import com.thy.route.exception.ResourceNotFoundException;
import com.thy.route.repository.LocationRepository;
import com.thy.route.repository.TransportationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TransportationService {

    private final TransportationRepository transportationRepository;
    private final LocationRepository locationRepository;

    public List<TransportationResponse> findAll() {
        return transportationRepository.findAll().stream()
                .map(TransportationResponse::from)
                .toList();
    }

    public TransportationResponse findById(Long id) {
        return TransportationResponse.from(getTransportationOrThrow(id));
    }

    @Transactional
    @CacheEvict(value = "routes", allEntries = true)
    public TransportationResponse create(TransportationRequest request) {
        Location origin = locationRepository.findById(request.getOriginLocationId())
                .orElseThrow(() -> new ResourceNotFoundException("Location", "id", request.getOriginLocationId()));
        Location destination = locationRepository.findById(request.getDestinationLocationId())
                .orElseThrow(() -> new ResourceNotFoundException("Location", "id", request.getDestinationLocationId()));

        checkDuplicate(request.getOriginLocationId(), request.getDestinationLocationId(), request.getTransportationType(), request.getCompany(), null);

        Transportation transportation = Transportation.builder()
                .originLocation(origin)
                .destinationLocation(destination)
                .transportationType(request.getTransportationType())
                .company(request.getCompany())
                .price(request.getPrice())
                .operatingDays(request.getOperatingDays())
                .build();
        return TransportationResponse.from(transportationRepository.save(transportation));
    }

    @Transactional
    @CacheEvict(value = "routes", allEntries = true)
    public TransportationResponse update(Long id, TransportationRequest request) {
        Transportation transportation = getTransportationOrThrow(id);
        Location origin = locationRepository.findById(request.getOriginLocationId())
                .orElseThrow(() -> new ResourceNotFoundException("Location", "id", request.getOriginLocationId()));
        Location destination = locationRepository.findById(request.getDestinationLocationId())
                .orElseThrow(() -> new ResourceNotFoundException("Location", "id", request.getDestinationLocationId()));

        checkDuplicate(request.getOriginLocationId(), request.getDestinationLocationId(), request.getTransportationType(), request.getCompany(), id);

        transportation.setOriginLocation(origin);
        transportation.setDestinationLocation(destination);
        transportation.setTransportationType(request.getTransportationType());
        transportation.setCompany(request.getCompany());
        transportation.setPrice(request.getPrice());
        transportation.setOperatingDays(request.getOperatingDays());
        return TransportationResponse.from(transportationRepository.save(transportation));
    }

    @Transactional
    @CacheEvict(value = "routes", allEntries = true)
    public void delete(Long id) {
        if (!transportationRepository.existsById(id)) {
            throw new ResourceNotFoundException("Transportation", "id", id);
        }
        transportationRepository.deleteById(id);
    }

    private void checkDuplicate(Long originId, Long destinationId, com.thy.route.entity.TransportationType type, String company, Long excludeId) {
        boolean exists;
        if (excludeId != null) {
            exists = transportationRepository.existsByOriginLocationIdAndDestinationLocationIdAndTransportationTypeAndCompanyAndIdNot(
                    originId, destinationId, type, company, excludeId);
        } else {
            exists = transportationRepository.existsByOriginLocationIdAndDestinationLocationIdAndTransportationTypeAndCompany(
                    originId, destinationId, type, company);
        }
        if (exists) {
            throw new DuplicateResourceException("Transportation", "origin-destination-type-company",
                    originId + "-" + destinationId + "-" + type + "-" + company);
        }
    }

    private Transportation getTransportationOrThrow(Long id) {
        return transportationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Transportation", "id", id));
    }
}
