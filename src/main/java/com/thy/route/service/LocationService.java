package com.thy.route.service;

import com.thy.route.dto.request.LocationRequest;
import com.thy.route.dto.response.LocationResponse;
import com.thy.route.entity.Location;
import com.thy.route.exception.DuplicateResourceException;
import com.thy.route.exception.ResourceNotFoundException;
import com.thy.route.repository.LocationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class LocationService {

    private final LocationRepository locationRepository;

    public List<LocationResponse> findAll() {
        return locationRepository.findAll().stream()
                .map(LocationResponse::from)
                .toList();
    }

    public LocationResponse findById(Long id) {
        return LocationResponse.from(getLocationOrThrow(id));
    }

    @Transactional
    @CacheEvict(value = "routes", allEntries = true)
    public LocationResponse create(LocationRequest request) {
        if (locationRepository.existsByLocationCode(request.getLocationCode())) {
            throw new DuplicateResourceException("Location", "locationCode", request.getLocationCode());
        }
        Location location = Location.builder()
                .name(request.getName())
                .country(request.getCountry())
                .city(request.getCity())
                .locationCode(request.getLocationCode())
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .build();
        return LocationResponse.from(locationRepository.save(location));
    }

    @Transactional
    @CacheEvict(value = "routes", allEntries = true)
    public LocationResponse update(Long id, LocationRequest request) {
        Location location = getLocationOrThrow(id);
        locationRepository.findByLocationCode(request.getLocationCode())
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new DuplicateResourceException("Location", "locationCode", request.getLocationCode());
                });
        location.setName(request.getName());
        location.setCountry(request.getCountry());
        location.setCity(request.getCity());
        location.setLocationCode(request.getLocationCode());
        location.setLatitude(request.getLatitude());
        location.setLongitude(request.getLongitude());
        return LocationResponse.from(locationRepository.save(location));
    }

    @Transactional
    @CacheEvict(value = "routes", allEntries = true)
    public void delete(Long id) {
        if (!locationRepository.existsById(id)) {
            throw new ResourceNotFoundException("Location", "id", id);
        }
        locationRepository.deleteById(id);
    }

    private Location getLocationOrThrow(Long id) {
        return locationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Location", "id", id));
    }
}
