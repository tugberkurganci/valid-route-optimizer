package com.thy.route.service;

import com.thy.route.dto.request.OfferRequest;
import com.thy.route.dto.response.OfferResponse;
import com.thy.route.entity.Location;
import com.thy.route.entity.Offer;
import com.thy.route.exception.BadRequestException;
import com.thy.route.exception.ResourceNotFoundException;
import com.thy.route.repository.LocationRepository;
import com.thy.route.repository.OfferRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OfferService {

    private final OfferRepository offerRepository;
    private final LocationRepository locationRepository;

    public List<OfferResponse> findAll() {
        return offerRepository.findAll().stream()
                .map(OfferResponse::from)
                .toList();
    }

    public OfferResponse findById(Long id) {
        return OfferResponse.from(getOfferOrThrow(id));
    }

    public List<OfferResponse> findActiveOffers() {
        return offerRepository.findActiveOffersByDate(LocalDate.now()).stream()
                .map(OfferResponse::from)
                .toList();
    }

    @Transactional
    @CacheEvict(value = "routes", allEntries = true)
    public OfferResponse create(OfferRequest request) {
        validateDateRange(request);

        Location origin = resolveLocation(request.getOriginLocationId());
        Location destination = resolveLocation(request.getDestinationLocationId());

        Offer offer = Offer.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .originLocation(origin)
                .destinationLocation(destination)
                .transportationType(request.getTransportationType())
                .discountPercentage(request.getDiscountPercentage())
                .validFrom(request.getValidFrom())
                .validTo(request.getValidTo())
                .active(true)
                .build();

        return OfferResponse.from(offerRepository.save(offer));
    }

    @Transactional
    @CacheEvict(value = "routes", allEntries = true)
    public OfferResponse update(Long id, OfferRequest request) {
        Offer offer = getOfferOrThrow(id);
        validateDateRange(request);

        Location origin = resolveLocation(request.getOriginLocationId());
        Location destination = resolveLocation(request.getDestinationLocationId());

        offer.setTitle(request.getTitle());
        offer.setDescription(request.getDescription());
        offer.setOriginLocation(origin);
        offer.setDestinationLocation(destination);
        offer.setTransportationType(request.getTransportationType());
        offer.setDiscountPercentage(request.getDiscountPercentage());
        offer.setValidFrom(request.getValidFrom());
        offer.setValidTo(request.getValidTo());

        return OfferResponse.from(offerRepository.save(offer));
    }

    @Transactional
    @CacheEvict(value = "routes", allEntries = true)
    public OfferResponse toggleActive(Long id) {
        Offer offer = getOfferOrThrow(id);
        offer.setActive(!offer.getActive());
        return OfferResponse.from(offerRepository.save(offer));
    }

    @Transactional
    @CacheEvict(value = "routes", allEntries = true)
    public void delete(Long id) {
        if (!offerRepository.existsById(id)) {
            throw new ResourceNotFoundException("Offer", "id", id);
        }
        offerRepository.deleteById(id);
    }

    private void validateDateRange(OfferRequest request) {
        if (request.getValidTo().isBefore(request.getValidFrom())) {
            throw new BadRequestException("Valid to date must be after valid from date");
        }
    }

    private Location resolveLocation(Long locationId) {
        if (locationId == null) {
            return null;
        }
        return locationRepository.findById(locationId)
                .orElseThrow(() -> new ResourceNotFoundException("Location", "id", locationId));
    }

    private Offer getOfferOrThrow(Long id) {
        return offerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Offer", "id", id));
    }
}
