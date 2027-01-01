package io.orderkit.otp;

import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;

import org.apache.xmlrpc.client.XmlRpcClient;
import org.apache.xmlrpc.client.XmlRpcClientConfigImpl;

/**
 * Apache XML-RPC 클라이언트 기반 인증번호 발송 어댑터.
 *
 * 벤더 종속 구현이 아니라 XML-RPC 형식의 발송 서버를 대상으로 하는 일반화된 어댑터다.
 * 메서드 이름과 파라미터 순서는 생성자로 주입하며, 메시지 형식은 {@link #send}에서
 * {@code String.format(messageFormat, code)}로 만든다.
 */
public class XmlRpcOtpSender implements OtpSender {

	public static final String DEFAULT_MESSAGE_FORMAT = "[OrderKit] 인증번호 [%s]";

	private final String endpointUrl;
	private final String methodName;
	private final String apiId;
	private final String apiKey;
	private final String senderId;
	private final String messageFormat;
	private final int connectTimeoutMillis;
	private final int replyTimeoutMillis;

	public XmlRpcOtpSender(String endpointUrl, String methodName, String apiId,
			String apiKey, String senderId) {
		this(endpointUrl, methodName, apiId, apiKey, senderId, DEFAULT_MESSAGE_FORMAT, 3000, 5000);
	}

	public XmlRpcOtpSender(String endpointUrl, String methodName, String apiId,
			String apiKey, String senderId, String messageFormat,
			int connectTimeoutMillis, int replyTimeoutMillis) {
		this.endpointUrl = requireText(endpointUrl, "endpointUrl");
		this.methodName = requireText(methodName, "methodName");
		this.apiId = apiId == null ? "" : apiId;
		this.apiKey = apiKey == null ? "" : apiKey;
		this.senderId = requireText(senderId, "senderId");
		if (messageFormat == null || messageFormat.indexOf("%s") < 0) {
			throw new IllegalArgumentException("messageFormat must contain %s");
		}
		if (connectTimeoutMillis < 1 || replyTimeoutMillis < 1) {
			throw new IllegalArgumentException("timeouts must be positive");
		}
		this.messageFormat = messageFormat;
		this.connectTimeoutMillis = connectTimeoutMillis;
		this.replyTimeoutMillis = replyTimeoutMillis;
	}

	@Override
	public void send(String phone, String purpose, String code) {
		String message = String.format(messageFormat, code);
		try {
			XmlRpcClientConfigImpl config = new XmlRpcClientConfigImpl();
			config.setServerURL(new URL(endpointUrl));
			config.setConnectionTimeout(connectTimeoutMillis);
			config.setReplyTimeout(replyTimeoutMillis);
			XmlRpcClient client = new XmlRpcClient();
			client.setConfig(config);
			Object[] params = new Object[] { apiId, apiKey, senderId, phone, message };
			client.execute(methodName, params);
		} catch (MalformedURLException e) {
			throw new OtpDeliveryException("invalid endpoint URL", e);
		} catch (IOException e) {
			throw new OtpDeliveryException("XML-RPC call failed: " + e.getMessage(), e);
		} catch (org.apache.xmlrpc.XmlRpcException e) {
			throw new OtpDeliveryException("XML-RPC call failed: " + e.getMessage(), e);
		}
	}

	private static String requireText(String value, String name) {
		if (value == null || value.trim().length() == 0) {
			throw new IllegalArgumentException(name + " must not be empty");
		}
		return value.trim();
	}
}
