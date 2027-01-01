package io.orderkit.webguard;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

/**
 * 세션 토큰 기반 CSRF 인터셉터.
 *
 * - 안전한 메서드(GET/HEAD/OPTIONS/TRACE)에서 세션에 토큰이 없으면 생성하고 요청 속성 "_csrf"로 노출한다.
 * - 변경 메서드에서는 헤더(X-CSRF-Token) 또는 파라미터(_csrf)의 값이 세션 토큰과 일치해야 통과한다.
 */
public class CsrfInterceptor implements HandlerInterceptor {

	public static final String SESSION_TOKEN_KEY = "orderkit.csrfToken";
	public static final String REQUEST_ATTRIBUTE = "_csrf";
	public static final String HEADER_NAME = "X-CSRF-Token";
	public static final String PARAM_NAME = "_csrf";

	private static final int TOKEN_BYTES = 32;
	private static final SecureRandom RANDOM = new SecureRandom();
	private static final Set<String> SAFE_METHODS = new HashSet<String>(
			Arrays.asList("GET", "HEAD", "OPTIONS", "TRACE"));

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
		String method = request.getMethod();
		if (method != null && SAFE_METHODS.contains(method.toUpperCase(Locale.ENGLISH))) {
			request.setAttribute(REQUEST_ATTRIBUTE, ensureToken(request));
			return true;
		}

		HttpSession session = request.getSession(false);
		String expected = session == null ? null : (String) session.getAttribute(SESSION_TOKEN_KEY);
		String actual = request.getHeader(HEADER_NAME);
		if (actual == null || actual.length() == 0) {
			actual = request.getParameter(PARAM_NAME);
		}
		if (expected == null || actual == null || !constantTimeEquals(expected, actual)) {
			reject(response);
			return false;
		}
		request.setAttribute(REQUEST_ATTRIBUTE, expected);
		return true;
	}

	/**
	 * 로그인 직후 등 세션 고정 공격을 막기 위해 토큰을 폐기한다. 다음 안전한 요청에서 새 토큰이 발급된다.
	 */
	public static void rotateToken(HttpServletRequest request) {
		HttpSession session = request.getSession(false);
		if (session != null) {
			session.removeAttribute(SESSION_TOKEN_KEY);
		}
	}

	private static String ensureToken(HttpServletRequest request) {
		HttpSession session = request.getSession(true);
		Object existing = session.getAttribute(SESSION_TOKEN_KEY);
		if (existing instanceof String && ((String) existing).length() > 0) {
			return (String) existing;
		}
		byte[] bytes = new byte[TOKEN_BYTES];
		RANDOM.nextBytes(bytes);
		String token = Base64Url.encode(bytes);
		session.setAttribute(SESSION_TOKEN_KEY, token);
		return token;
	}

	private static boolean constantTimeEquals(String expected, String actual) {
		return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
				actual.getBytes(StandardCharsets.UTF_8));
	}

	private void reject(HttpServletResponse response) throws IOException {
		response.setStatus(HttpServletResponse.SC_FORBIDDEN);
		response.setContentType("application/json;charset=UTF-8");
		response.getWriter().write("{\"error\":\"csrf\"}");
	}

	@Override
	public void postHandle(HttpServletRequest request, HttpServletResponse response, Object handler,
			ModelAndView modelAndView) throws Exception {
	}

	@Override
	public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler,
			Exception ex) throws Exception {
	}
}
