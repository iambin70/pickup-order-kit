package io.orderkit.idempotency;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * Idempotency-Key 헤더 기반 중복 요청 차단 및 응답 재생 필터.
 *
 * - 변경 메서드(POST/PUT/PATCH/DELETE)에 키가 있어야 한다.
 * - 같은 키로 같은 요청이 완료된 뒤 다시 오면 저장된 응답을 그대로 돌려준다.
 * - 같은 키로 다른 요청(지문 불일치)이 오면 422, 처리 중이면 409를 반환한다.
 * - 5xx 응답이나 예외가 발생하면 키를 해제해 같은 키로 재시도할 수 있다.
 */
public class IdempotentRequestFilter implements Filter {

	public static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";
	public static final String REPLAYED_HEADER = "Idempotent-Replayed";
	public static final long DEFAULT_TTL_MILLIS = 24L * 60L * 60L * 1000L;
	public static final int DEFAULT_MAX_BODY_BYTES = 1024 * 1024;
	public static final int DEFAULT_MAX_STORED_RESPONSE_BYTES = 256 * 1024;

	private static final Pattern KEY_PATTERN = Pattern.compile("^[A-Za-z0-9_.:-]{8,128}$");
	private static final Set<String> MUTATING_METHODS = new HashSet<String>(
			Arrays.asList("POST", "PUT", "PATCH", "DELETE"));

	private final IdempotencyStore store;
	private final TimeSource timeSource;
	private final long ttlMillis;
	private final int maxBodyBytes;
	private final int maxStoredResponseBytes;

	public IdempotentRequestFilter(IdempotencyStore store) {
		this(store, TimeSource.SYSTEM, DEFAULT_TTL_MILLIS, DEFAULT_MAX_BODY_BYTES, DEFAULT_MAX_STORED_RESPONSE_BYTES);
	}

	public IdempotentRequestFilter(IdempotencyStore store, TimeSource timeSource, long ttlMillis,
			int maxBodyBytes, int maxStoredResponseBytes) {
		if (store == null) {
			throw new IllegalArgumentException("store must not be null");
		}
		if (timeSource == null) {
			throw new IllegalArgumentException("timeSource must not be null");
		}
		if (ttlMillis <= 0) {
			throw new IllegalArgumentException("ttlMillis must be positive");
		}
		if (maxBodyBytes < 1 || maxStoredResponseBytes < 1) {
			throw new IllegalArgumentException("size limits must be positive");
		}
		this.store = store;
		this.timeSource = timeSource;
		this.ttlMillis = ttlMillis;
		this.maxBodyBytes = maxBodyBytes;
		this.maxStoredResponseBytes = maxStoredResponseBytes;
	}

	@Override
	public void init(FilterConfig filterConfig) throws ServletException {
	}

	@Override
	public void destroy() {
	}

	@Override
	public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
			throws IOException, ServletException {
		HttpServletRequest httpRequest = (HttpServletRequest) request;
		HttpServletResponse httpResponse = (HttpServletResponse) response;

		if (!MUTATING_METHODS.contains(httpRequest.getMethod().toUpperCase(Locale.ENGLISH))) {
			chain.doFilter(request, response);
			return;
		}

		String key = httpRequest.getHeader(IDEMPOTENCY_KEY_HEADER);
		if (key == null || key.trim().length() == 0) {
			writeJson(httpResponse, HttpServletResponse.SC_BAD_REQUEST, "idempotency_key_required",
					"Idempotency-Key header is required");
			return;
		}
		key = key.trim();
		if (!KEY_PATTERN.matcher(key).matches()) {
			writeJson(httpResponse, HttpServletResponse.SC_BAD_REQUEST, "invalid_idempotency_key",
					"Idempotency-Key must be 8-128 characters of [A-Za-z0-9_.:-]");
			return;
		}

		byte[] body;
		try {
			body = readBody(httpRequest, maxBodyBytes);
		} catch (PayloadTooLargeException e) {
			writeJson(httpResponse, 413, "request_too_large", "request body is too large");
			return;
		}

		String fingerprint = IdempotencyFingerprint.compute(httpRequest.getMethod(),
				httpRequest.getRequestURI(), httpRequest.getQueryString(), body);
		long now = timeSource.currentTimeMillis();

		IdempotencyRecord existing = store.find(key, now);
		if (existing != null) {
			handleExisting(existing, fingerprint, httpResponse);
			return;
		}
		if (!store.tryInsert(key, fingerprint, now, now + ttlMillis)) {
			existing = store.find(key, now);
			if (existing != null) {
				handleExisting(existing, fingerprint, httpResponse);
			} else {
				writeJson(httpResponse, HttpServletResponse.SC_CONFLICT, "idempotency_in_progress",
						"request with this idempotency key is in progress");
			}
			return;
		}

		CachedBodyRequestWrapper wrappedRequest = new CachedBodyRequestWrapper(httpRequest, body);
		CachedResponseWrapper wrappedResponse = new CachedResponseWrapper(httpResponse);
		try {
			chain.doFilter(wrappedRequest, wrappedResponse);
			byte[] captured = wrappedResponse.getCapturedBody();
			int status = wrappedResponse.getStatus();
			if (status >= 500 || captured.length > maxStoredResponseBytes) {
				store.release(key);
			} else {
				String charsetName = charsetName(wrappedResponse.getCharacterEncoding());
				String responseText = new String(captured, Charset.forName(charsetName));
				long completedAt = timeSource.currentTimeMillis();
				store.complete(key, status, wrappedResponse.getContentType(), responseText,
						completedAt, completedAt + ttlMillis);
			}
			httpResponse.getOutputStream().write(captured);
			httpResponse.flushBuffer();
		} catch (IOException e) {
			store.release(key);
			throw e;
		} catch (ServletException e) {
			store.release(key);
			throw e;
		} catch (RuntimeException e) {
			store.release(key);
			throw e;
		}
	}

	private void handleExisting(IdempotencyRecord existing, String fingerprint, HttpServletResponse response)
			throws IOException {
		if (!existing.getFingerprint().equals(fingerprint)) {
			writeJson(response, 422, "idempotency_key_reuse",
					"Idempotency-Key was already used with a different request");
			return;
		}
		if (existing.getStatus() == IdempotencyStatus.IN_PROGRESS) {
			response.setHeader("Retry-After", "1");
			writeJson(response, HttpServletResponse.SC_CONFLICT, "idempotency_in_progress",
					"request with this idempotency key is in progress");
			return;
		}
		response.setStatus(existing.getResponseStatus());
		if (existing.getResponseContentType() != null) {
			response.setContentType(existing.getResponseContentType());
		}
		String charsetName = charsetFromContentType(existing.getResponseContentType());
		byte[] bytes = existing.getResponseBody() == null ? new byte[0]
				: existing.getResponseBody().getBytes(Charset.forName(charsetName));
		response.setHeader(REPLAYED_HEADER, "true");
		response.setContentLength(bytes.length);
		response.getOutputStream().write(bytes);
		response.flushBuffer();
	}

	private static void writeJson(HttpServletResponse response, int status, String error, String message)
			throws IOException {
		response.setStatus(status);
		response.setContentType("application/json;charset=UTF-8");
		response.getWriter().write("{\"error\":\"" + error + "\",\"message\":\"" + message + "\"}");
		response.flushBuffer();
	}

	private static byte[] readBody(HttpServletRequest request, int maxBytes) throws IOException {
		InputStream input = request.getInputStream();
		ByteArrayOutputStream output = new ByteArrayOutputStream();
		byte[] buffer = new byte[1024];
		int total = 0;
		int read;
		while ((read = input.read(buffer)) >= 0) {
			total += read;
			if (total > maxBytes) {
				throw new PayloadTooLargeException();
			}
			output.write(buffer, 0, read);
		}
		return output.toByteArray();
	}

	private static String charsetName(String encoding) {
		if (encoding == null || encoding.trim().length() == 0) {
			return "UTF-8";
		}
		try {
			return Charset.forName(encoding.trim()).name();
		} catch (RuntimeException e) {
			return "UTF-8";
		}
	}

	private static String charsetFromContentType(String contentType) {
		if (contentType != null) {
			String[] parts = contentType.split(";");
			for (int i = 0; i < parts.length; i++) {
				String part = parts[i].trim();
				if (part.toLowerCase(Locale.ENGLISH).startsWith("charset=")) {
					return charsetName(part.substring("charset=".length()).replace("\"", ""));
				}
			}
		}
		return "UTF-8";
	}

	private static final class PayloadTooLargeException extends IOException {
		private static final long serialVersionUID = 1L;
	}
}
