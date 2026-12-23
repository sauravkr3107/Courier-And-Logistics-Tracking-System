package org.courier.logisticstrackingsystem.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.NamedAttributeNode;
import jakarta.persistence.NamedEntityGraph;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@NamedEntityGraph(name = "Shipment.details", attributeNodes = {
		@NamedAttributeNode("customer"), @NamedAttributeNode("payment"), @NamedAttributeNode("deliveryAgent"),
		@NamedAttributeNode("packageEntity"), @NamedAttributeNode("wareHouse")
})
@Table(indexes = {
		@Index(name = "idx_shipment_tracking", columnList = "trackingNumber"),
		@Index(name = "idx_shipment_route", columnList = "source, destination"),
		@Index(name = "idx_shipment_delivery_date", columnList = "deliveryDate"),
		@Index(name = "idx_shipment_customer", columnList = "customer_customer_id"),
		@Index(name = "idx_shipment_warehouse", columnList = "ware_house_ware_house_id"),
		@Index(name = "idx_shipment_agent", columnList = "delivery_agent_delivery_agent_id")
})
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class Shipment {
	
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer shipmentId;
	private String trackingNumber;
	private String source;
	private String destination;
	private Double weight;
	@CreationTimestamp
	private LocalDateTime shipmentDateTime;
	private LocalDate deliveryDate;
	@Enumerated(EnumType.STRING)
	private ShipmentStatus shipmentStatus;
	
	@JoinColumn
	@ManyToOne
	private Customer customer;
	
	@JoinColumn
	@OneToOne(cascade = CascadeType.ALL)
	private Payment payment;
	
	@JoinColumn
	@ManyToOne
	private DeliveryAgent deliveryAgent;
	
	@JoinColumn
	@OneToOne(cascade = CascadeType.ALL)
	private PackageEntity packageEntity;
	
	@JoinColumn
	@ManyToOne
	private WareHouse wareHouse;
	
	@OneToMany(mappedBy = "shipment", cascade = CascadeType.ALL)
	private List<TrackingHistory> trackingHistories;
}
