package org.courier.logisticstrackingsystem.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.courier.logisticstrackingsystem.entity.Shipment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShipmentRepository extends JpaRepository<Shipment, Integer>{

	@Override
	@EntityGraph("Shipment.details")
	List<Shipment> findAll();

	@Override
	@EntityGraph("Shipment.details")
	Page<Shipment> findAll(Pageable pageable);

	@EntityGraph("Shipment.details")
	Optional<Shipment> findByTrackingNumber(String trackingNumber);

	@EntityGraph("Shipment.details")
	List<Shipment> findByCustomerCustomerId(Integer customerId);

	@EntityGraph("Shipment.details")
	List<Shipment> findByWareHouseWareHouseId(Integer wareHouseId);

	@EntityGraph("Shipment.details")
	List<Shipment> findByDeliveryAgentDeliveryAgentId(Integer deliveryAgentId);

	@EntityGraph("Shipment.details")
	List<Shipment> findBySourceAndDestination(String source, String destination);

	@EntityGraph("Shipment.details")
	List<Shipment> findByDeliveryDate(LocalDate deliveryDate);

	boolean existsByCustomerCustomerId(Integer customerId);

	boolean existsByWareHouseWareHouseId(Integer wareHouseId);

	boolean existsByDeliveryAgentDeliveryAgentId(Integer deliveryAgentId);

	boolean existsByTrackingNumber(String trackingNumber);

}
