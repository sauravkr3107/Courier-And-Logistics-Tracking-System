package org.courier.logisticstrackingsystem;

import static org.junit.jupiter.api.Assertions.*;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.courier.logisticstrackingsystem.entity.Payment;
import org.courier.logisticstrackingsystem.repository.PaymentRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
		"spring.datasource.url=jdbc:h2:mem:courier;MODE=PostgreSQL",
		"spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa",
		"spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=create-drop" })
class CourierAndLogisticsTrackingSystemApplicationTests {

	@Value("${local.server.port}")
	private int port;
	@Autowired
	private ObjectMapper mapper;
	@Autowired
	private PaymentRepository payments;
	private final HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build();

	@AfterEach
	void closeClient() {
		client.close();
	}

	private String request(String method, String path, String json, int expected) throws Exception {
		var body = json == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(json);
		var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
				.header("Content-Type", "application/json").method(method, body).build();
		var result = client.send(request, HttpResponse.BodyHandlers.ofString());
		assertEquals(expected, result.statusCode(), () -> method + " " + path + ": " + result.body());
		return result.body();
	}

	private JsonNode api(String method, String path, String json, int expected) throws Exception {
		JsonNode response = mapper.readTree(request(method, path, json, expected));
		assertEquals(expected, response.path("statusCode").asInt(), path);
		if (expected < 300) {
			assertTrue(response.hasNonNull("data"), path);
		}
		return response.path("data");
	}

	private void checkReads(String... paths) throws Exception {
		for (String path : paths) {
			assertFalse(api("GET", path, null, 200).isEmpty(), path);
		}
	}

	@Test
	void swaggerDocumentsAllOperations() throws Exception {
		assertTrue(request("GET", "/swagger-ui.html", null, 200).contains("swagger-ui-bundle.js"));
		assertTrue(request("GET", "/swagger-ui/swagger-initializer.js", null, 200).contains("/v3/api-docs"));
		JsonNode paths = mapper.readTree(request("GET", "/v3/api-docs", null, 200)).path("paths");
		int operations = 0;
		for (JsonNode path : paths) {
			operations += path.size();
		}
		assertEquals(50, operations);
	}

	@Test
	void courierLifecycle() throws Exception {
		api("POST", "/customer", """
				{"customerName":"Test","email":"a@example.com","customerPhone":"1234567890"}
				""", 201);
		api("PATCH", "/customer/customerId/1", """
				{"email":"new@example.com","customerPhone":"1234567891"}
				""", 200);
		checkReads("/customer", "/customer/customerId/1", "/customer/email/new@example.com",
				"/customer/contact/1234567891", "/customer/page/0/10/customerId");

		api("POST", "/deliveryAgent", """
				{"deliveryAgentName":"Agent","vehicleNumber":"A1","deliveryAgentPhone":"9876543210",
				 "rating":5,"availablityStatus":false}
				""", 201);
		api("PATCH", "/deliveryAgent/deliveryAgentId/1", """
				{"vehicleNumber":"A2","deliveryAgentPhone":"9876543211"}
				""", 200);
		api("PATCH", "/deliveryAgent/deliveryAgentId/1/availability", null, 200);
		checkReads("/deliveryAgent", "/deliveryAgent/deliveryAgentId/1", "/deliveryAgent/vehicleNumber/A2",
				"/deliveryAgent/deliveryContact/9876543211", "/deliveryAgent/rating/4");

		api("POST", "/wareHouse", """
				{"location":"Delhi","contactNumber":"2222222222","capacity":50}
				""", 200);
		api("PUT", "/wareHouse", """
				{"wareHouseId":1,"location":"Delhi","contactNumber":"2222222222","capacity":60}
				""", 200);
		checkReads("/wareHouse", "/wareHouse/wareHouseId/1", "/wareHouse/location/Delhi",
				"/wareHouse/capacity/60", "/wareHouse/capacityGreaterThan/50");

		JsonNode shipment = api("POST", "/shipment", """
				{"trackingNumber":"TRK1","source":"Delhi","destination":"Mumbai","weight":2,
				 "deliveryDate":"2027-01-20","shipmentStatus":"ORDER_PLACED","customer":{"customerId":1},
				 "deliveryAgent":{"deliveryAgentId":1},"wareHouse":{"wareHouseId":1},
				 "payment":{"paymentStatus":"PENDING"},"packageEntity":{"packageType":"PACKED","fragile":true},
				 "trackingHistories":[{"trackingHistoryStatus":"SHIPMENT_CREATED"},{"trackingHistoryStatus":"PICKED_UP"}]}
				""", 201);
		assertEquals(400, shipment.path("payment").path("amount").asInt());
		assertTrue(shipment.path("payment").path("paymentDateTime").isNull());
		api("PUT", "/shipment/shipmentId/1/shipmentStatus/IN_TRANSIT", null, 200);
		api("POST", "/shipment/shipmentId/1/deliveryAgentId/1", null, 200);
		api("POST", "/shipment/shipmentId/1/wareHouseId/1", null, 200);
		checkReads("/shipment", "/shipment/shipmentId/1", "/shipment/trackingNumber/TRK1",
				"/shipment/customerId/1", "/shipment/wareHouseId/1", "/shipment/deliveryAgentId/1",
				"/shipment/source/Delhi/destination/Mumbai", "/shipment/deliveryDate?deliveryDate=2027-01-20",
				"/shipment/pageNumber/0/pageSize/10/fieldName/shipmentId");
		checkReads("/packageEntity", "/packageEntity/packageEntityId/1", "/packageEntity/packageType/PACKED");
		checkReads("/trackingHistory", "/trackingHistory/trackingHistoryId/1",
				"/trackingHistory/trackingHistoryStatus/SHIPMENT_CREATED");
		assertEquals("PICKED_UP", api("GET", "/trackingHistory/trackingNumber/TRK1", null, 200)
				.path("trackingHistoryStatus").asString());
		String successPath = "/payment/paymentId/1/paymentStatus/SUCCESS";
		JsonNode paymentTime = api("PATCH", successPath, null, 200).path("paymentDateTime");
		assertTrue(paymentTime.isString());
		assertEquals(paymentTime, api("PATCH", successPath, null, 200).path("paymentDateTime"));
		checkReads("/payment");
		assertEquals(paymentTime, api("GET", "/payment/paymentId/1", null, 200).path("paymentDateTime"));

		api("DELETE", "/payment/paymentId/1", null, 409);
		int id = payments.save(new Payment()).getPaymentId();
		api("DELETE", "/payment/paymentId/" + id, null, 200);
		assertFalse(payments.existsById(id));
		api("DELETE", "/customer/customerId/1", null, 409);
		api("DELETE", "/shipment/shipmentId/1", null, 200);
		api("GET", "/shipment/shipmentId/1", null, 404);
		assertTrue(api("GET", "/deliveryAgent/deliveryAgentId/1", null, 200).path("availablityStatus").asBoolean());
		JsonNode paidShipment = api("POST", "/shipment", """
				{"trackingNumber":"TRK2","weight":1,"customer":{"customerId":1},
				 "deliveryAgent":{"deliveryAgentId":1},"wareHouse":{"wareHouseId":1},
				 "payment":{"paymentStatus":"SUCCESS"},"packageEntity":{"packageType":"PACKED"}}
				""", 201);
		JsonNode paid = paidShipment.path("payment");
		assertTrue(paid.path("paymentDateTime").isString());
		assertEquals(paid.path("paymentDateTime"), api("GET", "/payment/paymentId/" + paid.path("paymentId").asInt(),
				null, 200).path("paymentDateTime"));
		String paidPath = "/shipment/shipmentId/" + paidShipment.path("shipmentId").asInt();
		api("PUT", paidPath + "/shipmentStatus/DELIVERED", null, 200);
		assertTrue(api("GET", "/deliveryAgent/deliveryAgentId/1", null, 200).path("availablityStatus").asBoolean());
		api("DELETE", paidPath, null, 200);
		api("DELETE", "/customer/customerId/1", null, 200);
		api("DELETE", "/deliveryAgent/deliveryAgentId/1", null, 200);
		api("DELETE", "/wareHouse/wareHouseId/1", null, 200);
	}

}
