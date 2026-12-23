package org.courier.logisticstrackingsystem.exceptions;

import org.courier.logisticstrackingsystem.dto.ResponseStructure;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

	@ExceptionHandler({ ContactNotFoundException.class, EmailNotFoundException.class, IdNotFoundException.class,
			NoLocationFoundException.class, NoRecordAvailableException.class, TrackingNumberNotFoundException.class,
			VehicleNumberNotFoundException.class })
	public ResponseEntity<ResponseStructure<String>> handleNotFound(RuntimeException ex) {
		ResponseStructure<String> response = new ResponseStructure<>();

		response.setStatusCode(HttpStatus.NOT_FOUND.value());
		response.setMessage(ex.getMessage());
		response.setData("Failure");

		return new ResponseEntity<>(response, HttpStatus.NOT_FOUND);
	}

	@ExceptionHandler(IllegalArgumentException.class)
	public ResponseEntity<ResponseStructure<String>> handleBadRequest(IllegalArgumentException ex) {
		ResponseStructure<String> response = new ResponseStructure<>();

		response.setStatusCode(HttpStatus.BAD_REQUEST.value());
		response.setMessage(ex.getMessage());
		response.setData("Failure");

		return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
	}

	@ExceptionHandler(ConflictException.class)
	public ResponseEntity<ResponseStructure<String>> handleConflict(ConflictException ex) {
		ResponseStructure<String> response = new ResponseStructure<>();

		response.setStatusCode(HttpStatus.CONFLICT.value());
		response.setMessage(ex.getMessage());
		response.setData("Failure");

		return new ResponseEntity<>(response, HttpStatus.CONFLICT);
	}

	@ExceptionHandler(DataIntegrityViolationException.class)
	public ResponseEntity<ResponseStructure<String>> handleDataConflict() {
		ResponseStructure<String> response = new ResponseStructure<>();

		response.setStatusCode(HttpStatus.CONFLICT.value());
		response.setMessage("Request conflicts with existing data");
		response.setData("Failure");

		return new ResponseEntity<>(response, HttpStatus.CONFLICT);
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ResponseStructure<String>> handleUnexpected(Exception ex) {
		log.error("Unexpected request failure", ex);
		ResponseStructure<String> response = new ResponseStructure<>();

		response.setStatusCode(HttpStatus.INTERNAL_SERVER_ERROR.value());
		response.setMessage("Internal server error");
		response.setData("Failure");

		return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
	}

	@Override
	protected ResponseEntity<Object> createResponseEntity(Object body, HttpHeaders headers,
			HttpStatusCode status, WebRequest request) {
		String message = body instanceof ProblemDetail detail && detail.getDetail() != null
				? detail.getDetail() : "Request failed";
		if (status.is5xxServerError()) {
			message = "Internal server error";
		}

		ResponseStructure<String> response = new ResponseStructure<>();

		response.setStatusCode(status.value());
		response.setMessage(message);
		response.setData("Failure");

		return new ResponseEntity<>(response, headers, status);
	}
}
