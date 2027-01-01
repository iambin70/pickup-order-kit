package io.orderkit.notification;

import java.io.IOException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * 레거시 GCM HTTP 연결 서버 형식의 푸시 발송기.
 *
 * GCM은 종료된 서비스이므로 실제 운영에는 사용할 수 없다. 당시 연동 구조(HTTP 전송 추상화,
 * JSON 요청/응답 처리, 재시도 가능 오류 구분)를 그대로 보여주기 위한 어댑터이며,
 * 테스트는 로컬 가짜 서버를 대상으로 수행한다.
 */
public class LegacyGcmPushSender implements PushSender {

	public static final String DEFAULT_ENDPOINT = "https://android.googleapis.com/gcm/send";
	private static final ObjectMapper MAPPER = new ObjectMapper();
	private static final int MAX_ERROR_BODY = 200;

	private final HttpTransport transport;
	private final String endpointUrl;
	private final String serverKey;

	public LegacyGcmPushSender(HttpTransport transport, String serverKey) {
		this(transport, DEFAULT_ENDPOINT, serverKey);
	}

	public LegacyGcmPushSender(HttpTransport transport, String endpointUrl, String serverKey) {
		if (transport == null) {
			throw new IllegalArgumentException("transport must not be null");
		}
		if (endpointUrl == null || endpointUrl.trim().length() == 0) {
			throw new IllegalArgumentException("endpointUrl must not be empty");
		}
		if (serverKey == null || serverKey.trim().length() == 0) {
			throw new IllegalArgumentException("serverKey must not be empty");
		}
		this.transport = transport;
		this.endpointUrl = endpointUrl.trim();
		this.serverKey = serverKey.trim();
	}

	@Override
	public String name() {
		return "gcm-legacy";
	}

	@Override
	public PushResult send(PushMessage message) {
		if (message == null) {
			throw new IllegalArgumentException("message must not be null");
		}
		Map<String, Object> notification = new LinkedHashMap<String, Object>();
		notification.put("title", message.getTitle());
		notification.put("body", message.getBody());
		Map<String, Object> payload = new LinkedHashMap<String, Object>();
		payload.put("registration_ids", Collections.singletonList(message.getToken()));
		payload.put("notification", notification);
		payload.put("data", message.getData());

		String requestBody;
		try {
			requestBody = MAPPER.writeValueAsString(payload);
		} catch (IOException e) {
			return PushResult.failure("SERIALIZATION_ERROR", e.getMessage(), false);
		}

		HttpResponse response;
		try {
			Map<String, String> headers = new LinkedHashMap<String, String>();
			headers.put("Authorization", "key=" + serverKey);
			response = transport.post(endpointUrl, headers, requestBody);
		} catch (IOException e) {
			return PushResult.failure("NETWORK_ERROR", e.getMessage(), true);
		}

		int status = response.getStatusCode();
		if (status != 200) {
			boolean retryable = status == 429 || status >= 500;
			return PushResult.failure("HTTP_" + status, truncate(response.getBody()), retryable);
		}
		try {
			JsonNode root = MAPPER.readTree(response.getBody());
			int successCount = root.path("success").asInt(0);
			JsonNode results = root.path("results");
			JsonNode first = results.isArray() && results.size() > 0 ? results.get(0) : null;
			if (successCount > 0) {
				String messageId = first == null || first.path("message_id").isMissingNode()
						? null : first.path("message_id").asText();
				return PushResult.success(messageId);
			}
			String error = first == null || first.path("error").isMissingNode()
					? null : first.path("error").asText();
			if (error == null) {
				return PushResult.failure("GCM_FAILURE", truncate(response.getBody()), false);
			}
			boolean retryable = "Unavailable".equals(error) || "InternalServerError".equals(error);
			return PushResult.failure(error, error, retryable);
		} catch (IOException e) {
			return PushResult.failure("INVALID_RESPONSE", e.getMessage(), true);
		}
	}

	private static String truncate(String text) {
		if (text == null || text.length() <= MAX_ERROR_BODY) {
			return text;
		}
		return text.substring(0, MAX_ERROR_BODY);
	}
}
