<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="ko">
<head>
	<meta charset="UTF-8">
	<title>관리자 로그인 - pickup-order-sample</title>
</head>
<body>
<h1>픽업 주문 관리자</h1>
<c:if test="${not empty error}">
	<p style="color: #b91c1c"><c:out value="${error}"/></p>
</c:if>
<form method="post" action="${pageContext.request.contextPath}/admin/login">
	<input type="hidden" name="_csrf" value="${_csrf}">
	<p>아이디 <input type="text" name="username" required></p>
	<p>비밀번호 <input type="password" name="password" required></p>
	<button type="submit">로그인</button>
</form>
<p>데모 계정: admin / admin1234</p>
</body>
</html>
