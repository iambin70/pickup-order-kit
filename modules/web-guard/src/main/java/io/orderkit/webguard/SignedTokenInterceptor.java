package io.orderkit.webguard;

import java.io.IOException;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

/**
 * Authorization: Bearer 토큰을 검증하는 앱 API용 인터셉터.
 *
 * - 토큰은 헤더로만 받는다. 쿼리 문자열에 토큰이 있으면 거부한다(로그/리퍼러 유출 방지).
 * - CORS 사전 요청(OPTIONS)은 통과시킨다.
 */
public class SignedTokenInterceptor implements HandlerInterceptor {

	public static final String PRINCIPAL_ATTRIBUTE = "io.orderkit.webguard.principal";
	public static final String AUTHORIZATION_HEADER = "Authorization";
	public static final String BEARER_PREFIX = "Bearer ";
	public static final String DEFAULT_QUERY_TOKEN_PARAM = "access_token";

	private final AppTokenService tokenService;
	private final String queryTokenParam;

	public SignedTokenInterceptor(AppTokenService tokenService) {
		this(tokenService, DEFAULT_QUERY_TOKEN_PARAM);
	}

	public SignedTokenInterceptor(AppTokenService tokenService, String queryTokenParam) {
		if (tokenService == null) {
			throw new IllegalArgumentException("tokenService must not be null");
		}
		if (queryTokenParam == null || queryTokenParam.trim().length() == 0) {
			throw new IllegalArgumentException("queryTokenParam must not be empty");
		}
		this.tokenService = tokenService;
		this.queryTokenParam = queryTokenParam;
	}

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
		if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
			return true;
		}
		if (hasQueryToken(request)) {
			reject(response, "token_in_query");
			return false;
		}
		String header = request.getHeader(AUTHORIZATION_HEADER);
		if (header == null || !header.startsWith(BEARER_PREFIX)) {
			reject(response, "unauthorized");
			return false;
		}
		AppPrincipal principal = tokenService.verify(header.substring(BEARER_PREFIX.length()));
		if (principal == null) {
			reject(response, "unauthorized");
			return false;
		}
		request.setAttribute(PRINCIPAL_ATTRIBUTE, principal);
		response.setHeader("Cache-Control", "no-store");
		return true;
	}

	private boolean hasQueryToken(HttpServletRequest request) {
		String query = request.getQueryString();
		if (query == null || query.length() == 0) {
			return false;
		}
		String[] pairs = query.split("&");
		for (int i = 0; i < pairs.length; i++) {
			String pair = pairs[i];
			int eq = pair.indexOf('=');
			String name = eq >= 0 ? pair.substring(0, eq) : pair;
			if (queryTokenParam.equals(name)) {
				return true;
			}
		}
		return false;
	}

	private void reject(HttpServletResponse response, String code) throws IOException {
		response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
		response.setContentType("application/json;charset=UTF-8");
		response.getWriter().write("{\"error\":\"" + code + "\"}");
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
