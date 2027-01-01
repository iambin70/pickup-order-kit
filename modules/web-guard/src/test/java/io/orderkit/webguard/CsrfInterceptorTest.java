package io.orderkit.webguard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

public class CsrfInterceptorTest {

	private CsrfInterceptor interceptor;

	@Before
	public void setUp() {
		interceptor = new CsrfInterceptor();
	}

	@Test
	public void createsAndExposesTokenOnSafeRequest() throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/admin/login");
		MockHttpServletResponse response = new MockHttpServletResponse();

		assertTrue(interceptor.preHandle(request, response, new Object()));

		String token = (String) request.getAttribute(CsrfInterceptor.REQUEST_ATTRIBUTE);
		assertNotNull(token);
		assertTrue(token.length() >= 32);
		assertEquals(token, request.getSession().getAttribute(CsrfInterceptor.SESSION_TOKEN_KEY));
	}

	@Test
	public void acceptsMatchingHeaderToken() throws Exception {
		MockHttpServletRequest getRequest = new MockHttpServletRequest("GET", "/admin");
		interceptor.preHandle(getRequest, new MockHttpServletResponse(), new Object());
		String token = (String) getRequest.getAttribute(CsrfInterceptor.REQUEST_ATTRIBUTE);

		MockHttpServletRequest postRequest = new MockHttpServletRequest("POST", "/admin/menu/add");
		postRequest.setSession((org.springframework.mock.web.MockHttpSession) getRequest.getSession());
		postRequest.addHeader(CsrfInterceptor.HEADER_NAME, token);

		assertTrue(interceptor.preHandle(postRequest, new MockHttpServletResponse(), new Object()));
	}

	@Test
	public void rejectsMissingToken() throws Exception {
		MockHttpServletRequest getRequest = new MockHttpServletRequest("GET", "/admin");
		interceptor.preHandle(getRequest, new MockHttpServletResponse(), new Object());

		MockHttpServletRequest postRequest = new MockHttpServletRequest("POST", "/admin/menu/add");
		postRequest.setSession((org.springframework.mock.web.MockHttpSession) getRequest.getSession());
		MockHttpServletResponse response = new MockHttpServletResponse();

		assertFalse(interceptor.preHandle(postRequest, response, new Object()));
		assertEquals(403, response.getStatus());
		assertTrue(response.getContentAsString().contains("csrf"));
	}

	@Test
	public void rotatedTokenInvalidatesPreviousToken() throws Exception {
		MockHttpServletRequest getRequest = new MockHttpServletRequest("GET", "/admin");
		interceptor.preHandle(getRequest, new MockHttpServletResponse(), new Object());
		String oldToken = (String) getRequest.getAttribute(CsrfInterceptor.REQUEST_ATTRIBUTE);

		CsrfInterceptor.rotateToken(getRequest);

		MockHttpServletRequest afterRotate = new MockHttpServletRequest("POST", "/admin/menu/add");
		afterRotate.setSession((org.springframework.mock.web.MockHttpSession) getRequest.getSession());
		afterRotate.addHeader(CsrfInterceptor.HEADER_NAME, oldToken);
		assertFalse(interceptor.preHandle(afterRotate, new MockHttpServletResponse(), new Object()));

		MockHttpServletRequest nextGet = new MockHttpServletRequest("GET", "/admin");
		nextGet.setSession((org.springframework.mock.web.MockHttpSession) getRequest.getSession());
		interceptor.preHandle(nextGet, new MockHttpServletResponse(), new Object());
		String newToken = (String) nextGet.getAttribute(CsrfInterceptor.REQUEST_ATTRIBUTE);
		assertNotNull(newToken);
		assertNotEquals(oldToken, newToken);
	}
}
