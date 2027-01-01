package io.orderkit.otp;

public interface OtpStore {

	OtpEntry find(String phone);

	void save(OtpEntry entry);

	void remove(String phone);
}
