package io.orderkit.sample;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.util.Map;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.fasterxml.jackson.databind.ObjectMapper;

import io.orderkit.orderflow.OrderService;
import io.orderkit.orderflow.OrderStatus;
import io.orderkit.sample.config.RootConfig;
import io.orderkit.sample.config.WebConfig;
import io.orderkit.webguard.CsrfInterceptor;

@RunWith(SpringJUnit4ClassRunner.class)
@WebAppConfiguration
@ContextConfiguration(classes = { RootConfig.class, WebConfig.class })
public class SampleAppIntegrationTest {

	private final ObjectMapper mapper = new ObjectMapper();

	@Autowired
	private WebApplicationContext webApplicationContext;

	@Autowired
	private OrderService orderService;

	private MockMvc mockMvc;

	@Before
	public void setUp() {
		mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
	}

	@Test
	public void adminLoginCsrfAndOrderLifecycle() throws Exception {
		String token = token("customer-1");
		long orderId = createOrder(token, "강남점", 12000);

		mockMvc.perform(get("/admin/orders"))
				.andExpect(status().isFound())
				.andExpect(redirectedUrl("/admin/login"));
		mockMvc.perform(post("/admin/login")
				.param("username", "admin")
				.param("password", "admin1234"))
				.andExpect(status().isForbidden());

		MockHttpSession session = new MockHttpSession();
		mockMvc.perform(get("/admin/login").session(session))
				.andExpect(status().isOk())
				.andExpect(view().name("admin/login"));
		String csrf = (String) session.getAttribute(CsrfInterceptor.SESSION_TOKEN_KEY);
		assertNotNull(csrf);
		mockMvc.perform(post("/admin/login")
				.session(session)
				.param("_csrf", csrf)
				.param("username", "admin")
				.param("password", "admin1234"))
				.andExpect(status().isFound())
				.andExpect(redirectedUrl("/admin/orders"));
		assertEquals("admin", session.getAttribute("orderkit.sample.admin"));

		mockMvc.perform(get("/admin/orders").session(session))
				.andExpect(status().isOk())
				.andExpect(view().name("admin/orders"));
		String newCsrf = (String) session.getAttribute(CsrfInterceptor.SESSION_TOKEN_KEY);
		assertFalse(csrf.equals(newCsrf));

		command(session, newCsrf, orderId, "ACCEPT", "accept-" + orderId);
		command(session, newCsrf, orderId, "PICK_UP", "pickup-" + orderId);
		assertEquals(OrderStatus.PICKED_UP, orderService.getOrder(orderId).getStatus());

		// 같은 폼을 다시 제출해도 상태가 중복 전이되지 않는다.
		command(session, newCsrf, orderId, "PICK_UP", "pickup-" + orderId);
		assertEquals(OrderStatus.PICKED_UP, orderService.getOrder(orderId).getStatus());
	}

	@Test
	public void apiOrderCancelIsIdempotent() throws Exception {
		String token = token("customer-2");
		mockMvc.perform(get("/api/orders/1"))
				.andExpect(status().isUnauthorized());

		long orderId = createOrder(token, "판교점", 8000);
		mockMvc.perform(get("/api/orders/" + orderId)
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk());
		mockMvc.perform(post("/api/orders/" + orderId + "/cancel")
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isBadRequest());

		MvcResult canceled = mockMvc.perform(post("/api/orders/" + orderId + "/cancel")
				.header("Authorization", "Bearer " + token)
				.header("Idempotency-Key", "cancel-key-0001"))
				.andExpect(status().isOk())
				.andReturn();
		Map<String, Object> body = readMap(canceled);
		assertEquals("CANCELED", body.get("status"));
		assertEquals(Boolean.FALSE, body.get("replayed"));

		MvcResult replayed = mockMvc.perform(post("/api/orders/" + orderId + "/cancel")
				.header("Authorization", "Bearer " + token)
				.header("Idempotency-Key", "cancel-key-0001"))
				.andExpect(status().isOk())
				.andReturn();
		body = readMap(replayed);
		assertEquals("CANCELED", body.get("status"));
		assertTrue(Boolean.TRUE.equals(body.get("replayed")));
	}

	private void command(MockHttpSession session, String csrf, long orderId,
			String command, String idempotencyKey) throws Exception {
		mockMvc.perform(post("/admin/orders/" + orderId + "/command")
				.session(session)
				.param("_csrf", csrf)
				.param("command", command)
				.param("idempotencyKey", idempotencyKey))
				.andExpect(status().isFound())
				.andExpect(redirectedUrl("/admin/orders"));
	}

	private String token(String subject) throws Exception {
		MvcResult result = mockMvc.perform(post("/api/auth/token")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"subject\":\"" + subject + "\"}"))
				.andExpect(status().isOk())
				.andReturn();
		return (String) readMap(result).get("token");
	}

	private long createOrder(String token, String storeRef, long amount) throws Exception {
		MvcResult result = mockMvc.perform(post("/api/orders")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"storeRef\":\"" + storeRef + "\",\"amount\":" + amount + "}"))
				.andExpect(status().isCreated())
				.andReturn();
		return ((Number) readMap(result).get("id")).longValue();
	}

	@SuppressWarnings("unchecked")
	private Map<String, Object> readMap(MvcResult result) throws Exception {
		return mapper.readValue(result.getResponse().getContentAsByteArray(), Map.class);
	}
}
