package io.orderkit.payment;

public interface PaymentGateway {

	String name();

	PaymentGatewayResult approve(PaymentGatewayRequest request);

	PaymentGatewayResult cancel(PaymentGatewayRequest request);
}
