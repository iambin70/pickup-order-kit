package io.orderkit.payment;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class FakePaymentGateway implements PaymentGateway {

	private final String name;
	private final List<PaymentGatewayRequest> approveRequests = new ArrayList<PaymentGatewayRequest>();
	private final List<PaymentGatewayRequest> cancelRequests = new ArrayList<PaymentGatewayRequest>();
	private boolean failApprove;
	private boolean failCancel;
	private String approveErrorCode = "PG_DECLINED";
	private String cancelErrorCode = "PG_CANCEL_FAILED";
	private int approveCounter;
	private int cancelCounter;

	public FakePaymentGateway() {
		this("fake-pg");
	}

	public FakePaymentGateway(String name) {
		this.name = name;
	}

	@Override
	public String name() {
		return name;
	}

	@Override
	public synchronized PaymentGatewayResult approve(PaymentGatewayRequest request) {
		approveRequests.add(request);
		if (failApprove) {
			return PaymentGatewayResult.failure(approveErrorCode, "approve rejected by fake gateway");
		}
		approveCounter++;
		return PaymentGatewayResult.success("fake-approve-" + approveCounter);
	}

	@Override
	public synchronized PaymentGatewayResult cancel(PaymentGatewayRequest request) {
		cancelRequests.add(request);
		if (failCancel) {
			return PaymentGatewayResult.failure(cancelErrorCode, "cancel rejected by fake gateway");
		}
		cancelCounter++;
		return PaymentGatewayResult.success("fake-refund-" + cancelCounter);
	}

	public synchronized void setFailApprove(boolean failApprove) {
		this.failApprove = failApprove;
	}

	public synchronized void setFailCancel(boolean failCancel) {
		this.failCancel = failCancel;
	}

	public synchronized List<PaymentGatewayRequest> getApproveRequests() {
		return Collections.unmodifiableList(new ArrayList<PaymentGatewayRequest>(approveRequests));
	}

	public synchronized List<PaymentGatewayRequest> getCancelRequests() {
		return Collections.unmodifiableList(new ArrayList<PaymentGatewayRequest>(cancelRequests));
	}

	public synchronized int approveCount() {
		return approveRequests.size();
	}

	public synchronized int cancelCount() {
		return cancelRequests.size();
	}

	public synchronized void reset() {
		approveRequests.clear();
		cancelRequests.clear();
		failApprove = false;
		failCancel = false;
		approveCounter = 0;
		cancelCounter = 0;
	}
}
