package org.courier.logisticstrackingsystem.repository;

import java.util.List;
import java.util.Optional;

import org.courier.logisticstrackingsystem.entity.TrackingHistory;
import org.courier.logisticstrackingsystem.entity.ShipmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TrackingHistoryRepository extends JpaRepository<TrackingHistory, Integer>{

	Optional<TrackingHistory> findFirstByShipmentTrackingNumberOrderByTrackingHistoryIdDesc(String trackingNumber);

	List<TrackingHistory> findByTrackingHistoryStatus(ShipmentStatus trackingHistoryStatus);

}
