package org.courier.logisticstrackingsystem.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.courier.logisticstrackingsystem.dto.ResponseStructure;
import org.courier.logisticstrackingsystem.entity.Customer;
import org.courier.logisticstrackingsystem.entity.DeliveryAgent;
import org.courier.logisticstrackingsystem.entity.PaymentStatus;
import org.courier.logisticstrackingsystem.entity.Shipment;
import org.courier.logisticstrackingsystem.entity.ShipmentStatus;
import org.courier.logisticstrackingsystem.entity.TrackingHistory;
import org.courier.logisticstrackingsystem.entity.WareHouse;
import org.courier.logisticstrackingsystem.exceptions.IdNotFoundException;
import org.courier.logisticstrackingsystem.exceptions.NoRecordAvailableException;
import org.courier.logisticstrackingsystem.repository.CustomerRepository;
import org.courier.logisticstrackingsystem.repository.DeliveryAgentRepository;
import org.courier.logisticstrackingsystem.repository.ShipmentRepository;
import org.courier.logisticstrackingsystem.repository.WareHouseRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ShipmentServiceImpl implements ShipmentService {
	private static final Set<ShipmentStatus> CLOSED_STATUSES = Set.of(ShipmentStatus.DELIVERED,
			ShipmentStatus.CANCELLED, ShipmentStatus.RETURNED, ShipmentStatus.RETURNED_TO_SENDER);

	private boolean isActive(ShipmentStatus status) {
		return status == null || !CLOSED_STATUSES.contains(status);
	}

	private void releaseAgent(Shipment shipment) {
		DeliveryAgent agent = shipment.getDeliveryAgent();
		if (agent != null && isActive(shipment.getShipmentStatus()) && !shipmentRepository.hasOtherActiveShipment(
				agent.getDeliveryAgentId(), shipment.getShipmentId(), CLOSED_STATUSES)) {
			agent.setAvailablityStatus(true);
		}
	}
	
	@Autowired
	private CustomerRepository customerRepository;
	
	@Autowired
	private ShipmentRepository shipmentRepository;
	
	@Autowired
	private DeliveryAgentRepository deliveryAgentRepository;
	
	@Autowired
	private WareHouseRepository wareHouseRepository;

	@Override
	public ResponseEntity<ResponseStructure<Shipment>> saveShipment(Shipment shipment) {
		if (shipment.getTrackingNumber() == null || shipment.getTrackingNumber().isBlank()) {
			return shipmentError(HttpStatus.BAD_REQUEST, "Tracking number is required");
		}
		if (shipment.getWeight() == null || shipment.getWeight() <= 0) {
			return shipmentError(HttpStatus.BAD_REQUEST, "Weight must be greater than zero");
		}
		
		if (shipment.getCustomer() == null || shipment.getCustomer().getCustomerId() == null) {
			return shipmentError(HttpStatus.BAD_REQUEST, "Customer ID is required");
		}
		
		if (shipment.getWareHouse() == null || shipment.getWareHouse().getWareHouseId() == null) {
			return shipmentError(HttpStatus.BAD_REQUEST, "Warehouse ID is required");
		}
		
		if (shipment.getDeliveryAgent() == null || shipment.getDeliveryAgent().getDeliveryAgentId() == null) {
			return shipmentError(HttpStatus.BAD_REQUEST, "Delivery agent ID is required");
		}
		
		if (shipment.getPackageEntity() == null) {
			return shipmentError(HttpStatus.BAD_REQUEST, "Package is required");
		}
		
		if (shipment.getPayment() == null) {
			return shipmentError(HttpStatus.BAD_REQUEST, "Payment is required");
		}
		
		if (shipmentRepository.existsByTrackingNumber(shipment.getTrackingNumber())) {
			return shipmentError(HttpStatus.CONFLICT, "Tracking number already exists");
		}
		
		Optional<DeliveryAgent> agent = deliveryAgentRepository.findById(shipment.getDeliveryAgent().getDeliveryAgentId());
		if (!agent.isPresent()) {
			return shipmentError(HttpStatus.NOT_FOUND, "Delivery agent not found");
		}
		
		if (!Boolean.TRUE.equals(agent.get().getAvailablityStatus())) {
			return shipmentError(HttpStatus.CONFLICT, "Delivery agent is unavailable");
		}
		
		Optional<Customer> customer = customerRepository.findById(shipment.getCustomer().getCustomerId());
		
		if (!customer.isPresent()) {
			return shipmentError(HttpStatus.NOT_FOUND, "Customer not found");
		}
		
		Optional<WareHouse> wareHouse = wareHouseRepository.findById(shipment.getWareHouse().getWareHouseId());
		
		if (!wareHouse.isPresent()) {
			return shipmentError(HttpStatus.NOT_FOUND, "Warehouse not found");
		}
		
		if (shipment.getTrackingHistories() == null || shipment.getTrackingHistories().isEmpty()) {
			TrackingHistory history = new TrackingHistory();
			history.setLocation(shipment.getSource());
			history.setTrackingHistoryStatus(ShipmentStatus.SHIPMENT_CREATED);
			shipment.setTrackingHistories(new ArrayList<>());
			shipment.getTrackingHistories().add(history);
		}
		for (TrackingHistory history : shipment.getTrackingHistories()) {
			if (history == null) {
				return shipmentError(HttpStatus.BAD_REQUEST, "Tracking history cannot contain null entries");
			}
			history.setTrackingHistoryId(null);
			history.setShipment(shipment);
		}

		shipment.setShipmentId(null);
		shipment.getPayment().setPaymentId(null);
		shipment.getPackageEntity().setPackageEntityId(null);
		if (isActive(shipment.getShipmentStatus())) {
			agent.get().setAvailablityStatus(false);
		}
		shipment.setCustomer(customer.get());
		shipment.setWareHouse(wareHouse.get());
		shipment.setDeliveryAgent(agent.get());
		
		shipment.getPayment().setAmount(calculatePrice(shipment.getWeight(), shipment.getPackageEntity().getFragile()));
		shipment.getPayment().setPaymentDateTime(shipment.getPayment().getPaymentStatus() == PaymentStatus.SUCCESS
				? LocalDateTime.now().truncatedTo(ChronoUnit.MICROS) : null);
		shipment.getPayment().setShipment(shipment);
		shipment.getPackageEntity().setShipment(shipment);
		
		Shipment savedShipment = shipmentRepository.save(shipment);
		
		ResponseStructure<Shipment> response = new ResponseStructure<Shipment>();
		
		response.setStatusCode(HttpStatus.CREATED.value());
		response.setMessage("Shipment created successfully");
		response.setData(savedShipment);
		
		return new ResponseEntity<>(response, HttpStatus.CREATED);
	}

	private ResponseEntity<ResponseStructure<Shipment>> shipmentError(HttpStatus status, String message) {
		ResponseStructure<Shipment> response = new ResponseStructure<Shipment>();

		response.setStatusCode(status.value());
		response.setMessage(message);
		response.setData(null);

		return new ResponseEntity<>(response, status);
	}

	private double calculatePrice(Double weight, Boolean fragile) {
		double price;
		
		if (weight <= 1) {
			price = 100;
		}
		else if (weight <= 5) {
			price = 250;
		}
		else if (weight <= 10) {
			price = 500;
		}
		else {
			price = 800 + ((weight - 10) * 40);
		}
		
		if (Boolean.TRUE.equals(fragile)) {
			price += 150;
		}
		
		return price;
	}

	@Override
	public ResponseEntity<ResponseStructure<List<Shipment>>> getAllShipment() {
		
		List<Shipment> shipments = shipmentRepository.findAll();
		
		ResponseStructure<List<Shipment>> response = new ResponseStructure<List<Shipment>>();
		
		if (!shipments.isEmpty()) {
			response.setStatusCode(HttpStatus.OK.value());
			response.setMessage("All shipments record retrieved successfully");
			response.setData(shipments);
			
			return new ResponseEntity<>(response, HttpStatus.OK);
		}
		else {
			throw new NoRecordAvailableException("No records are found");
		}
	}

	@Override
	public ResponseEntity<ResponseStructure<Shipment>> getShipmentByShipmentId(Integer shipmentId) {
		
		Optional<Shipment> shipment = shipmentRepository.findById(shipmentId);
		
		ResponseStructure<Shipment> response = new ResponseStructure<Shipment>();
		
		if (shipment.isPresent()) {
			response.setStatusCode(HttpStatus.OK.value());
			response.setMessage("Shipment retrieved successfully");
			response.setData(shipment.get());
			
			return new ResponseEntity<>(response, HttpStatus.OK);
		}
		else {
			throw new IdNotFoundException("Id is not found");
		}
	}

	@Override
	public ResponseEntity<ResponseStructure<Shipment>> getShipmentByTrackingNumber(String trackingNumber) {
		
		Optional<Shipment> shipment = shipmentRepository.findByTrackingNumber(trackingNumber);
		
		ResponseStructure<Shipment> response = new ResponseStructure<Shipment>();
		
		if (shipment.isPresent()) {
			response.setStatusCode(HttpStatus.OK.value());
			response.setMessage("Shipment retrieved successfully");
			response.setData(shipment.get());
			
			return new ResponseEntity<>(response, HttpStatus.OK);
		}
		else {
			throw new NoRecordAvailableException("Tracking number is not found");
		}
	}

	@Override
	public ResponseEntity<ResponseStructure<Shipment>> updateShipmentByStatus(Integer shipmentId, ShipmentStatus shipmentStatus) {
		
		Optional<Shipment> opt = shipmentRepository.findById(shipmentId);
		
		ResponseStructure<Shipment> response = new ResponseStructure<Shipment>();
		
		if (opt.isPresent()) {
			Shipment shipment = opt.get();
			if (!isActive(shipmentStatus)) {
				releaseAgent(shipment);
			} else if (!isActive(shipment.getShipmentStatus())) {
				DeliveryAgent agent = shipment.getDeliveryAgent();
				if (agent == null || !Boolean.TRUE.equals(agent.getAvailablityStatus())) {
					return shipmentError(HttpStatus.CONFLICT, "Delivery agent is unavailable");
				}
				agent.setAvailablityStatus(false);
			}
			shipment.setShipmentStatus(shipmentStatus);
			
			response.setStatusCode(HttpStatus.OK.value());
			response.setMessage("Shipment status updated successfully");
			response.setData(shipmentRepository.save(shipment));
			
			return new ResponseEntity<>(response, HttpStatus.OK);
		}
		else {
			throw new IdNotFoundException("Id is not found");
		}
	}

	@Override
	public ResponseEntity<ResponseStructure<Shipment>> assignDeliveryAgent(Integer shipmentId, Integer deliveryAgentId) {
		
		Optional<DeliveryAgent> optAgent = deliveryAgentRepository.findById(deliveryAgentId);
		if (!optAgent.isPresent()) {
			throw new IdNotFoundException("Agent Id is not found");
		}
		
	    Optional<Shipment> optShipment = shipmentRepository.findById(shipmentId);
	    
		ResponseStructure<Shipment> response = new ResponseStructure<Shipment>();
		
		if (optShipment.isPresent()) {
			Shipment shipment = optShipment.get();
			
			if (isActive(shipment.getShipmentStatus()) && !optAgent.get().equals(shipment.getDeliveryAgent())) {
				if (!Boolean.TRUE.equals(optAgent.get().getAvailablityStatus())) {
					return shipmentError(HttpStatus.CONFLICT, "Delivery agent is unavailable");
				}
				releaseAgent(shipment);
				optAgent.get().setAvailablityStatus(false);
			}
			shipment.setDeliveryAgent(optAgent.get());
			
			response.setStatusCode(HttpStatus.OK.value());
			response.setMessage("Assigned Delivery Agent successfully");
			response.setData(shipmentRepository.save(shipment));
			
			return new ResponseEntity<>(response, HttpStatus.OK);
		}
		else {
			throw new IdNotFoundException("Shipment Id is not found");
		}
	}

	@Override
	public ResponseEntity<ResponseStructure<Shipment>> assignWareHouse(Integer shipmentId, Integer wareHouseId) {
		
		Optional<WareHouse> optWareHouse = wareHouseRepository.findById(wareHouseId);
		if (!optWareHouse.isPresent()) {
			throw new IdNotFoundException("WareHouse Id is not found");
		}
		
	    Optional<Shipment> optShipment = shipmentRepository.findById(shipmentId);
	    
		ResponseStructure<Shipment> response = new ResponseStructure<Shipment>();
		
		if (optShipment.isPresent()) {
			Shipment shipment = optShipment.get();
			
			shipment.setWareHouse(optWareHouse.get());
			
			response.setStatusCode(HttpStatus.OK.value());
			response.setMessage("Assigned Delivery Agent successfully");
			response.setData(shipmentRepository.save(shipment));
			
			return new ResponseEntity<>(response, HttpStatus.OK);
		}
		else {
			throw new IdNotFoundException("Shipment Id is not found");
		}
	}

	@Override
	public ResponseEntity<ResponseStructure<String>> deleteShipment(Integer shipmentId) {
		
		Optional<Shipment> shipment = shipmentRepository.findById(shipmentId);
		
		ResponseStructure<String> response = new ResponseStructure<String>();
		
		if (shipment.isPresent()) {
			releaseAgent(shipment.get());
			shipmentRepository.delete(shipment.get());
			
			response.setStatusCode(HttpStatus.OK.value());
			response.setMessage("Shipment deleted successfully");
			response.setData("Success");
			
			return new ResponseEntity<>(response, HttpStatus.OK);
		}
		else {
			throw new IdNotFoundException("Id is not found");
		}
	}

	@Override
	public ResponseEntity<ResponseStructure<List<Shipment>>> getShipmentByCustomerId(Integer customerId) {
		
		List<Shipment> shipment = shipmentRepository.findByCustomerCustomerId(customerId);
		
		ResponseStructure<List<Shipment>> response = new ResponseStructure<List<Shipment>>();
		
		if (!shipment.isEmpty()) {
			response.setStatusCode(HttpStatus.OK.value());
			response.setMessage("Shipment retrieved successfully");
			response.setData(shipment);
			
			return new ResponseEntity<>(response, HttpStatus.OK);
		}
		else {
			throw new IdNotFoundException("Customer Id is not found");
		}
	}

	@Override
	public ResponseEntity<ResponseStructure<List<Shipment>>> getShipmentByWareHouseId(Integer wareHouseId) {
		
		List<Shipment> shipment = shipmentRepository.findByWareHouseWareHouseId(wareHouseId);
		
		ResponseStructure<List<Shipment>> response = new ResponseStructure<List<Shipment>>();
		
		if (!shipment.isEmpty()) {
			response.setStatusCode(HttpStatus.OK.value());
			response.setMessage("Shipment retrieved successfully");
			response.setData(shipment);
			
			return new ResponseEntity<>(response, HttpStatus.OK);
		}
		else {
			throw new IdNotFoundException("WareHouse Id is not found");
		}
	}

	@Override
	public ResponseEntity<ResponseStructure<List<Shipment>>> getShipmentByDeliveryAgent(Integer deliveryAgentId) {
		
		List<Shipment> shipment = shipmentRepository.findByDeliveryAgentDeliveryAgentId(deliveryAgentId);
		
		ResponseStructure<List<Shipment>> response = new ResponseStructure<List<Shipment>>();
		
		if (!shipment.isEmpty()) {
			response.setStatusCode(HttpStatus.OK.value());
			response.setMessage("Shipment retrieved successfully");
			response.setData(shipment);
			
			return new ResponseEntity<>(response, HttpStatus.OK);
		}
		else {
			throw new IdNotFoundException("DeliveryAgent Id is not found");
		}
	}

	@Override
	public ResponseEntity<ResponseStructure<List<Shipment>>> getShipmentBySourceAndDestination(String source,
			String destination) {
		
		List<Shipment> shipment = shipmentRepository.findBySourceAndDestination(source, destination);
		
		ResponseStructure<List<Shipment>> response = new ResponseStructure<List<Shipment>>();
		
		if (!shipment.isEmpty()) {
			response.setStatusCode(HttpStatus.OK.value());
			response.setMessage("Shipment retrieved successfully");
			response.setData(shipment);
			
			return new ResponseEntity<>(response, HttpStatus.OK);
		}
		else {
			throw new NoRecordAvailableException("No records are found");
		}
	}

	@Override
	public ResponseEntity<ResponseStructure<List<Shipment>>> getShipmentByDeliveryDate(LocalDate deliveryDate) {
		
		List<Shipment> shipment = shipmentRepository.findByDeliveryDate(deliveryDate);
		
		ResponseStructure<List<Shipment>> response = new ResponseStructure<List<Shipment>>();
		
		if (!shipment.isEmpty()) {
			response.setStatusCode(HttpStatus.OK.value());
			response.setMessage("Shipment retrieved successfully");
			response.setData(shipment);
			
			return new ResponseEntity<>(response, HttpStatus.OK);
		}
		else {
			throw new NoRecordAvailableException("No records are found");
		}
	}

	@Override
	public ResponseEntity<ResponseStructure<Page<Shipment>>> getShipmentByPaginationAndSorting(Integer pageNumber,
			Integer pageSize, String fieldName) {
		
		Page<Shipment> page = shipmentRepository.findAll(PageRequest.of(pageNumber, pageSize, Sort.by(fieldName).descending()));
		
		ResponseStructure<Page<Shipment>> response = new ResponseStructure<Page<Shipment>>();
		
		if (!page.isEmpty()) {
			response.setStatusCode(HttpStatus.OK.value());
			response.setMessage("Shipment retrieved successfully");
			response.setData(page);
			
			return new ResponseEntity<>(response, HttpStatus.OK);
		}
		else {
			throw new NoRecordAvailableException("Data not available to be displayed");
		}
	}
	
}
