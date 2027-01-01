package io.orderkit.idempotency;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletResponse;

import org.junit.Before;
import org.junit.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

public class IdempotentRequestFilterTest {

	private static final String KEY = "order-key-0001";

	private MutableTimeSource timeSource;
	private InMemoryIdempotencyStore store;
	private IdempotentRequestFilter filter;

	@Before
	public void setUp() {
		timeSource = new MutableTimeSource(1000000L);
		store = new InMemoryIdempotencyStore();
		filter = new IdempotentRequestFilter(store, timeSource, 60000L, 1024 * 1024, 1024 * 1024);
	}

	@Test
	public void passesFirstRequestAndReplaysResponseForDuplicate() throws Exception {
		StubChain first = new StubChain(200, "{\"id\":1}");
		MockHttpServletResponse firstResponse = execute(post(KEY, "{\"amount\":100}"), first);
		assertEquals(1, first.calls);
		assertEquals(200, firstResponse.getStatus());
		assertEquals("{\"id\":1}", firstResponse.getContentAsString());
		assertNull(firstResponse.getHeader(IdempotentRequestFilter.REPLAYED_HEADER));

		StubChain second = new StubChain(500, "should not be called");
		MockHttpServletResponse secondResponse = execute(post(KEY, "{\"amount\":100}"), second);
		assertEquals(0, second.calls);
		assertEquals(200, secondResponse.getStatus());
		assertEquals("{\"id\":1}", secondResponse.getContentAsString());
		assertEquals("true", secondResponse.getHeader(IdempotentRequestFilter.REPLAYED_HEADER));
	}

	@Test
	public void rejectsSameKeyWithDifferentRequest() throws Exception {
		execute(post(KEY, "{\"amount\":100}"), new StubChain(200, "ok"));

		StubChain chain = new StubChain(200, "ok");
		MockHttpServletResponse response = execute(post(KEY, "{\"amount\":200}"), chain);

		assertEquals(0, chain.calls);
		assertEquals(422, response.getStatus());
		assertTrue(response.getContentAsString().contains("idempotency_key_reuse"));
	}

	@Test
	public void rejectsRequestDuringInProgress() throws Exception {
		byte[] body = "{\"amount\":100}".getBytes(StandardCharsets.UTF_8);
		String fingerprint = IdempotencyFingerprint.compute("POST", "/api/orders", null, body);
		store.tryInsert(KEY, fingerprint, 1000000L, 2000000L);

		StubChain chain = new StubChain(200, "ok");
		MockHttpServletResponse response = execute(post(KEY, "{\"amount\":100}"), chain);

		assertEquals(0, chain.calls);
		assertEquals(409, response.getStatus());
		assertTrue(response.getContentAsString().contains("idempotency_in_progress"));
		assertEquals("1", response.getHeader("Retry-After"));
	}

	@Test
	public void releasesKeyAfterServerError() throws Exception {
		StubChain failing = new StubChain(500, "boom");
		MockHttpServletResponse first = execute(post(KEY, "{}"), failing);
		assertEquals(1, failing.calls);
		assertEquals(500, first.getStatus());
		assertEquals("boom", first.getContentAsString());
		assertNull(store.find(KEY, 1000000L));

		StubChain retry = new StubChain(200, "recovered");
		MockHttpServletResponse second = execute(post(KEY, "{}"), retry);
		assertEquals(1, retry.calls);
		assertEquals(200, second.getStatus());
		assertEquals("recovered", second.getContentAsString());
	}

	@Test
	public void allowsNewExecutionAfterExpiry() throws Exception {
		execute(post(KEY, "{}"), new StubChain(200, "first"));
		timeSource.advance(60000L);

		StubChain second = new StubChain(200, "second");
		MockHttpServletResponse response = execute(post(KEY, "{}"), second);

		assertEquals(1, second.calls);
		assertEquals("second", response.getContentAsString());
		assertFalse(response.containsHeader(IdempotentRequestFilter.REPLAYED_HEADER));
	}

	private MockHttpServletResponse execute(MockHttpServletRequest request, FilterChain chain) throws Exception {
		MockHttpServletResponse response = new MockHttpServletResponse();
		filter.doFilter(request, response, chain);
		return response;
	}

	private static MockHttpServletRequest post(String key, String body) {
		MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/orders");
		request.setContentType("application/json");
		request.setCharacterEncoding("UTF-8");
		if (key != null) {
			request.addHeader(IdempotentRequestFilter.IDEMPOTENCY_KEY_HEADER, key);
		}
		request.setContent(body.getBytes(StandardCharsets.UTF_8));
		return request;
	}

	private static final class StubChain implements FilterChain {
		private final int status;
		private final String body;
		private int calls;

		StubChain(int status, String body) {
			this.status = status;
			this.body = body;
		}

		@Override
		public void doFilter(ServletRequest request, ServletResponse response) throws IOException {
			calls++;
			HttpServletResponse httpResponse = (HttpServletResponse) response;
			httpResponse.setStatus(status);
			httpResponse.setContentType("application/json");
			httpResponse.setCharacterEncoding("UTF-8");
			httpResponse.getWriter().write(body);
		}
	}
}
