package com.thy.route.repository;

import com.thy.route.entity.Offer;
import com.thy.route.entity.TransportationType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface OfferRepository extends JpaRepository<Offer, Long> {

    List<Offer> findByActiveTrue();

    @Query("SELECT o FROM Offer o WHERE o.active = true AND o.validFrom <= :date AND o.validTo >= :date")
    List<Offer> findActiveOffersByDate(@Param("date") LocalDate date);

    @Query("SELECT o FROM Offer o WHERE o.active = true AND o.validFrom <= :date AND o.validTo >= :date " +
            "AND (o.originLocation.id = :originId OR o.originLocation IS NULL) " +
            "AND (o.destinationLocation.id = :destId OR o.destinationLocation IS NULL)")
    List<Offer> findMatchingOffers(@Param("originId") Long originId,
                                   @Param("destId") Long destinationId,
                                   @Param("date") LocalDate date);

    @Query("SELECT o FROM Offer o WHERE o.active = true AND o.validFrom <= :date AND o.validTo >= :date " +
            "AND (o.originLocation.id = :originId OR o.originLocation IS NULL) " +
            "AND (o.destinationLocation.id = :destId OR o.destinationLocation IS NULL) " +
            "AND (o.transportationType = :type OR o.transportationType IS NULL)")
    List<Offer> findMatchingOffersForLeg(@Param("originId") Long originId,
                                         @Param("destId") Long destinationId,
                                         @Param("type") TransportationType type,
                                         @Param("date") LocalDate date);
}
