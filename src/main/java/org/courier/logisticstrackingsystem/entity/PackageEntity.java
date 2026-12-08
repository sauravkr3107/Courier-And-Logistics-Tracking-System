package org.courier.logisticstrackingsystem.entity;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class PackageEntity {
	
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer packageEntityId;
	@Enumerated(EnumType.STRING)
	private PackageType packageType;
	private Boolean fragile;
	private BigDecimal dimensions;
	
	@JsonIgnore
	@JoinColumn(name = "shipmentId", nullable = false, unique = true)
	@OneToOne
	private Shipment shipment;
}
