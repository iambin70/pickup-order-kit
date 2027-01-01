package io.orderkit.sample.web;

import java.util.LinkedHashMap;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;

import io.orderkit.orderflow.OrderAccessDeniedException;
import io.orderkit.orderflow.OrderActor;
import io.orderkit.orderflow.OrderCommand;
import io.orderkit.orderflow.OrderEntity;
import io.orderkit.orderflow.OrderFlowResult;
import io.orderkit.orderflow.OrderIdempotencyConflictException;
import io.orderkit.orderflow.OrderNotFoundException;
import io.orderkit.orderflow.OrderService;
import io.orderkit.orderflow.OrderTransitionException;
import io.orderkit.webguard.AppPrincipal;
import io.orderkit.webguard.AppTokenService;
import io.orderkit.webguard.SignedTokenInterceptor;

@Controller
public class ApiOrderController {

	private final OrderService orderService;
	private final AppTokenService tokenService;
	private final long tokenTtlSeconds;

	@Autowired
	public ApiOrderController(OrderService orderService, AppTokenService tokenService,
			@Value("${app.auth.token.ttl.seconds}") long tokenTtlSeconds) {
		this.orderService = orderService;
		this.tokenService = tokenService;
		this.tokenTtlSeconds = tokenTtlSeconds;
	}

	/**
	 * 데모용 토큰 발급. 실제 서비스라면 인증 절차를 거쳐야 한다.
	 */
	@RequestMapping(value = "/api/auth/token", method = RequestMethod.POST)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> token(@RequestBody Map<String, String> body) {
		String subject = body.get("subject");
		if (subject == null || subject.trim().length() == 0) {
			return error(HttpStatus.BAD_REQUEST, "subject_required");
		}
		subject = subject.trim();
		Map<String, Object> response = new LinkedHashMap<String, Object>();
		response.put("token", tokenService.issue(subject, tokenTtlSeconds));
		response.put("subject", subject);
		return new ResponseEntity<Map<String, Object>>(response, HttpStatus.OK);
	}

	@RequestMapping(value = "/api/orders", method = RequestMethod.POST)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> createOrder(HttpServletRequest request,
			@RequestBody Map<String, Object> body) {
		Object storeRefValue = body.get("storeRef");
		Object amountValue = body.get("amount");
		if (!(storeRefValue instanceof String) || !(amountValue instanceof Number)) {
			return error(HttpStatus.BAD_REQUEST, "storeRef_and_amount_required");
		}
		String storeRef = ((String) storeRefValue).trim();
		long amount = ((Number) amountValue).longValue();
		if (storeRef.length() == 0 || amount <= 0) {
			return error(HttpStatus.BAD_REQUEST, "invalid_order");
		}
		OrderFlowResult result = orderService.placeOrder(principal(request).getSubject(), storeRef, amount);
		return new ResponseEntity<Map<String, Object>>(orderJson(orderService.getOrder(result.getOrderId())),
				HttpStatus.CREATED);
	}

	@RequestMapping(value = "/api/orders/{id}", method = RequestMethod.GET)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> getOrder(HttpServletRequest request,
			@PathVariable("id") Long id) {
		OrderEntity order = ownedOrder(principal(request), id);
		if (order == null) {
			return error(HttpStatus.NOT_FOUND, "order_not_found");
		}
		return new ResponseEntity<Map<String, Object>>(orderJson(order), HttpStatus.OK);
	}

	@RequestMapping(value = "/api/orders/{id}/cancel", method = RequestMethod.POST)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> cancelOrder(HttpServletRequest request,
			@PathVariable("id") Long id,
			@RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
		if (idempotencyKey == null || idempotencyKey.trim().length() == 0) {
			return error(HttpStatus.BAD_REQUEST, "idempotency_key_required");
		}
		if (ownedOrder(principal(request), id) == null) {
			return error(HttpStatus.NOT_FOUND, "order_not_found");
		}
		OrderFlowResult result = orderService.applyCommand(id, idempotencyKey.trim(),
				OrderCommand.CANCEL, OrderActor.CUSTOMER);
		Map<String, Object> response = new LinkedHashMap<String, Object>();
		response.put("id", result.getOrderId());
		response.put("status", result.getStatus().name());
		response.put("replayed", Boolean.valueOf(result.isReplayed()));
		return new ResponseEntity<Map<String, Object>>(response, HttpStatus.OK);
	}

	@ExceptionHandler(OrderNotFoundException.class)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> handleNotFound(OrderNotFoundException e) {
		return error(HttpStatus.NOT_FOUND, "order_not_found");
	}

	@ExceptionHandler({ OrderTransitionException.class, OrderAccessDeniedException.class,
			OrderIdempotencyConflictException.class })
	@ResponseBody
	public ResponseEntity<Map<String, Object>> handleConflict(RuntimeException e) {
		return error(HttpStatus.CONFLICT, "order_conflict");
	}

	@ExceptionHandler(IllegalArgumentException.class)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> handleBadRequest(IllegalArgumentException e) {
		return error(HttpStatus.BAD_REQUEST, "bad_request");
	}

	private OrderEntity ownedOrder(AppPrincipal principal, Long id) {
		OrderEntity order = orderService.getOrder(id);
		return order.getCustomerRef().equals(principal.getSubject()) ? order : null;
	}

	private static AppPrincipal principal(HttpServletRequest request) {
		return (AppPrincipal) request.getAttribute(SignedTokenInterceptor.PRINCIPAL_ATTRIBUTE);
	}

	private static Map<String, Object> orderJson(OrderEntity order) {
		Map<String, Object> response = new LinkedHashMap<String, Object>();
		response.put("id", order.getId());
		response.put("storeRef", order.getStoreRef());
		response.put("amount", Long.valueOf(order.getAmount()));
		response.put("status", order.getStatus().name());
		return response;
	}

	private static ResponseEntity<Map<String, Object>> error(HttpStatus status, String code) {
		Map<String, Object> response = new LinkedHashMap<String, Object>();
		response.put("error", code);
		return new ResponseEntity<Map<String, Object>>(response, status);
	}
}
