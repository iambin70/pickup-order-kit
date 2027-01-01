package io.orderkit.sample.web;

import java.util.Locale;
import java.util.UUID;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;

import io.orderkit.orderflow.OrderActor;
import io.orderkit.orderflow.OrderCommand;
import io.orderkit.orderflow.OrderService;
import io.orderkit.webguard.CsrfInterceptor;
import io.orderkit.webguard.LoginAttemptService;
import io.orderkit.webguard.PasswordHasher;

@Controller
public class AdminController {

	private final OrderService orderService;
	private final PasswordHasher passwordHasher;
	private final LoginAttemptService loginAttemptService;
	private final String adminUsername;
	private final String adminPasswordHash;

	@Autowired
	public AdminController(OrderService orderService, PasswordHasher passwordHasher,
			LoginAttemptService loginAttemptService,
			@Value("${app.admin.username}") String adminUsername,
			@Value("${app.admin.password}") String adminPassword) {
		this.orderService = orderService;
		this.passwordHasher = passwordHasher;
		this.loginAttemptService = loginAttemptService;
		this.adminUsername = adminUsername;
		this.adminPasswordHash = passwordHasher.hash(adminPassword);
	}

	@RequestMapping(value = "/admin/login", method = RequestMethod.GET)
	public String loginPage(HttpServletRequest request) {
		HttpSession session = request.getSession(false);
		if (session != null && session.getAttribute(AdminSessionInterceptor.SESSION_ADMIN_KEY) != null) {
			return "redirect:/admin/orders";
		}
		return "admin/login";
	}

	@RequestMapping(value = "/admin/login", method = RequestMethod.POST)
	public String login(@RequestParam("username") String username,
			@RequestParam("password") String password,
			HttpServletRequest request, Model model) {
		String name = username == null ? "" : username.trim();
		String key = name + "|" + request.getRemoteAddr();
		if (loginAttemptService.isBlocked(key)) {
			model.addAttribute("error", "로그인 시도가 너무 많아 잠시 차단되었습니다.");
			return "admin/login";
		}
		if (!adminUsername.equals(name) || password == null
				|| !passwordHasher.matches(password, adminPasswordHash)) {
			loginAttemptService.loginFailed(key);
			model.addAttribute("error", "아이디 또는 비밀번호가 올바르지 않습니다.");
			return "admin/login";
		}
		loginAttemptService.loginSucceeded(key);
		CsrfInterceptor.rotateToken(request);
		request.getSession(true).setAttribute(AdminSessionInterceptor.SESSION_ADMIN_KEY, adminUsername);
		return "redirect:/admin/orders";
	}

	@RequestMapping(value = "/admin/logout", method = RequestMethod.POST)
	public String logout(HttpServletRequest request) {
		HttpSession session = request.getSession(false);
		if (session != null) {
			session.invalidate();
		}
		return "redirect:/admin/login";
	}

	@RequestMapping(value = "/admin/orders", method = RequestMethod.GET)
	public String orders(Model model) {
		model.addAttribute("orders", orderService.listOrders());
		return "admin/orders";
	}

	@RequestMapping(value = "/admin/orders/{id}/command", method = RequestMethod.POST)
	public String command(@PathVariable("id") Long id,
			@RequestParam("command") String command,
			@RequestParam(value = "idempotencyKey", required = false) String idempotencyKey) {
		try {
			OrderCommand orderCommand = OrderCommand.valueOf(command.trim().toUpperCase(Locale.ENGLISH));
			String key = idempotencyKey == null || idempotencyKey.trim().length() == 0
					? UUID.randomUUID().toString() : idempotencyKey.trim();
			orderService.applyCommand(id, key, orderCommand, OrderActor.STORE);
			return "redirect:/admin/orders";
		} catch (RuntimeException e) {
			return "redirect:/admin/orders?error=1";
		}
	}
}
