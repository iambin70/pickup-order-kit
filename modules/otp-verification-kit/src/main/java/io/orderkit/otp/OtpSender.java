package io.orderkit.otp;

public interface OtpSender {

	void send(String phone, String purpose, String code) throws OtpDeliveryException;
}
