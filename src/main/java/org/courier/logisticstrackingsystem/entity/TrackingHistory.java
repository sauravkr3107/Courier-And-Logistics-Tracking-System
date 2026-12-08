package org.courier.logisticstrackingsystem.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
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
	private TrackingHistoryStatus trackingHistoryStatus;
	
	@JsonIgnore
	@JoinColumn(name = "shipmentId", nullable = false, unique = true)
	@ManyToOne
	private Shipment shipment;
}
