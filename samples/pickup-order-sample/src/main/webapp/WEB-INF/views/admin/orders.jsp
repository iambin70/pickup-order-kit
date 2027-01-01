<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="ko">
<head>
	<meta charset="UTF-8">
	<title>주문 관리 - pickup-order-sample</title>
</head>
<body>
<nav>
	<strong>픽업 주문 관리</strong>
	<a href="${pageContext.request.contextPath}/admin/orders">주문</a>
	<form method="post" action="${pageContext.request.contextPath}/admin/logout" style="display:inline">
		<input type="hidden" name="_csrf" value="${_csrf}">
		<button type="submit">로그아웃</button>
	</form>
</nav>
<h1>주문 목록</h1>
<c:if test="${param.error eq '1'}">
	<p style="color: #b91c1c">처리할 수 없는 요청입니다.</p>
</c:if>
<table border="1" cellpadding="6">
	<tr><th>번호</th><th>매장</th><th>고객</th><th>금액</th><th>상태</th><th>처리</th></tr>
	<c:forEach var="order" items="${orders}">
		<tr>
			<td>${order.id}</td>
			<td><c:out value="${order.storeRef}"/></td>
			<td><c:out value="${order.customerRef}"/></td>
			<td>${order.amount}</td>
			<td>${order.status}</td>
			<td>
				<c:if test="${order.status eq 'REQUESTED'}">
					<form method="post" action="${pageContext.request.contextPath}/admin/orders/${order.id}/command" style="display:inline">
						<input type="hidden" name="_csrf" value="${_csrf}">
						<input type="hidden" name="command" value="ACCEPT">
						<input type="hidden" name="idempotencyKey" value="${order.id}-accept-${_csrf}">
						<button type="submit">수락</button>
					</form>
					<form method="post" action="${pageContext.request.contextPath}/admin/orders/${order.id}/command" style="display:inline">
						<input type="hidden" name="_csrf" value="${_csrf}">
						<input type="hidden" name="command" value="REJECT">
						<input type="hidden" name="idempotencyKey" value="${order.id}-reject-${_csrf}">
						<button type="submit">거절</button>
					</form>
				</c:if>
				<c:if test="${order.status eq 'ACCEPTED'}">
					<form method="post" action="${pageContext.request.contextPath}/admin/orders/${order.id}/command" style="display:inline">
						<input type="hidden" name="_csrf" value="${_csrf}">
						<input type="hidden" name="command" value="PICK_UP">
						<input type="hidden" name="idempotencyKey" value="${order.id}-pickup-${_csrf}">
						<button type="submit">픽업 확인</button>
					</form>
				</c:if>
				<c:if test="${order.status eq 'REQUESTED' or order.status eq 'ACCEPTED'}">
					<form method="post" action="${pageContext.request.contextPath}/admin/orders/${order.id}/command" style="display:inline">
						<input type="hidden" name="_csrf" value="${_csrf}">
						<input type="hidden" name="command" value="CANCEL">
						<input type="hidden" name="idempotencyKey" value="${order.id}-cancel-${_csrf}">
						<button type="submit">취소</button>
					</form>
				</c:if>
			</td>
		</tr>
	</c:forEach>
	<c:if test="${empty orders}">
		<tr><td colspan="6">주문이 없습니다.</td></tr>
	</c:if>
</table>
</body>
</html>
