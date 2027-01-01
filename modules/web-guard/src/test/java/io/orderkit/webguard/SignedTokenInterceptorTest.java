package io.orderkit.webguard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

public class SignedTokenInterceptorTest {

	private static final String SECRET = "0123456789abcdef0123456789abcdef";

	private MutableTimeSource timeSource;
	private AppTokenService tokenService;
	private SignedTokenInterceptor interceptor;

	@Before
	public void setUp() {
		timeSource = new MutableTimeSource(1000000L);
		tokenService = new AppTokenService(SECRET, timeSource);
		interceptor = new SignedTokenInterceptor(tokenService);
	}

	@Test
	public void authenticatesValidBearerToken() throws Exception {
		String token = tokenService.issue("customer-1", 60);
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/orders");
		request.addHeader("Authorization", "Bearer " + token);
		MockHttpServletResponse response = new MockHttpServletResponse();

		boolean allowed = interceptor.preHandle(request, response, new Object());

		assertTrue(allowed);
		AppPrincipal principal = (AppPrincipal) request.getAttribute(SignedTokenInterceptor.PRINCIPAL_ATTRIBUTE);
		assertNotNull(principal);
		assertEquals("customer-1", principal.getSubject());
		assertEquals("no-store", response.getHeader("Cache-Control"));
	}

	@Test
	public void rejectsQueryStringTokenEvenWithValidHeader() throws Exception {
		String token = tokenService.issue("customer-1", 60);
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/orders");
		request.setQueryString("page=1&access_token=" + token);
		request.addHeader("Authorization", "Bearer " + token);
		MockHttpServletResponse response = new MockHttpServletResponse();

		assertFalse(interceptor.preHandle(request, response, new Object()));
		assertEquals(401, response.getStatus());
		assertTrue(response.getContentAsString().contains("token_in_query"));
	}

	@Test
	public void letsPreflightRequestsThrough() throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest("OPTIONS", "/api/orders");
		MockHttpServletResponse response = new MockHttpServletResponse();

		assertTrue(interceptor.preHandle(request, response, new Object()));
		assertEquals(200, response.getStatus());
	}

	@Test
	public void rejectsExpiredToken() throws Exception {
		String token = tokenService.issue("customer-1", 60);
		timeSource.advance(60000L);
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/orders");
		request.addHeader("Authorization", "Bearer " + token);
		MockHttpServletResponse response = new MockHttpServletResponse();

		assertFalse(interceptor.preHandle(request, response, new Object()));
		assertEquals(401, response.getStatus());
	}
}
