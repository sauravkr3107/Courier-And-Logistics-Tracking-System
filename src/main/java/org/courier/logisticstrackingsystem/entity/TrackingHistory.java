package org.courier.logisticstrackingsystem.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(indexes = @Index(name = "idx_history_shipment", columnList = "shipment_shipment_id, trackingHistoryId"))
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class TrackingHistory {
	
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer trackingHistoryId;
	private String location;
	private String remarks;
	@Enumerated(EnumType.STRING)
	private ShipmentStatus trackingHistoryStatus;
	
	@JsonIgnore
	@JoinColumn(name = "shipment_shipment_id")
	@ManyToOne(fetch = FetchType.LAZY)
	private Shipment shipment;
}
