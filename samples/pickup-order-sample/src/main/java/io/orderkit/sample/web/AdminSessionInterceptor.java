package io.orderkit.sample.web;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

/**
 * 관리자 세션 인증 인터셉터. 세션이 없으면 로그인 화면으로 보낸다.
 */
public class AdminSessionInterceptor implements HandlerInterceptor {

	public static final String SESSION_ADMIN_KEY = "orderkit.sample.admin";

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
			throws Exception {
		HttpSession session = request.getSession(false);
		if (session == null || session.getAttribute(SESSION_ADMIN_KEY) == null) {
			response.sendRedirect(request.getContextPath() + "/admin/login");
			return false;
		}
		request.setAttribute("adminUsername", session.getAttribute(SESSION_ADMIN_KEY));
		return true;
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
