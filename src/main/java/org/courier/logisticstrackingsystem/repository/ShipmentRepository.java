package org.courier.logisticstrackingsystem.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.courier.logisticstrackingsystem.entity.Shipment;
import org.courier.logisticstrackingsystem.entity.ShipmentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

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

	@Query("""
			select count(s) > 0 from Shipment s
			where s.deliveryAgent.deliveryAgentId = :agentId and s.shipmentId <> :shipmentId
			and (s.shipmentStatus is null or s.shipmentStatus not in :closedStatuses)
			""")
	boolean hasOtherActiveShipment(Integer agentId, Integer shipmentId, Set<ShipmentStatus> closedStatuses);

	boolean existsByTrackingNumber(String trackingNumber);

}
