package com.thy.route.repository;

import com.thy.route.entity.Transportation;
import com.thy.route.entity.TransportationType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TransportationRepository extends JpaRepository<Transportation, Long> {

    @Query(value = "SELECT t.* FROM transportations t WHERE t.operating_days @> CAST(:dayOfWeek AS jsonb)",
            nativeQuery = true)
    List<Transportation> findByOperatingDay(@Param("dayOfWeek") String dayOfWeek);

    @Query(value = "SELECT t.* FROM transportations t WHERE t.operating_days @> CAST(:dayOfWeek AS jsonb) AND t.transportation_type = :type",
            nativeQuery = true)
    List<Transportation> findByOperatingDayAndType(@Param("dayOfWeek") String dayOfWeek,
                                                    @Param("type") String type);

    boolean existsByOriginLocationIdAndDestinationLocationIdAndTransportationTypeAndCompany(
            Long originLocationId, Long destinationLocationId, TransportationType transportationType, String company);

    boolean existsByOriginLocationIdAndDestinationLocationIdAndTransportationTypeAndCompanyAndIdNot(
            Long originLocationId, Long destinationLocationId, TransportationType transportationType, String company, Long id);
}
