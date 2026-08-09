<!DOCTYPE html>
<html lang="ja">
<head>
    <meta charset="UTF-8" />
    <title>ユーザー登録</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/app/css/styles.css" />
</head>
<body>
<div class="container">
    <h1>ユーザー登録</h1>

    <c:if test="${not empty errorMessage}">
        <div class="error">${f:h(errorMessage)}</div>
    </c:if>

    <form:form method="post" action="${pageContext.request.contextPath}/register"
               modelAttribute="userRegisterForm">
        <div>
            <label for="username">ユーザー名</label>
            <form:input id="username" path="username" type="text" />
            <form:errors path="username" cssClass="error" />
        </div>
        <div>
            <label for="email">メールアドレス</label>
            <form:input id="email" path="email" type="email" />
            <form:errors path="email" cssClass="error" />
        </div>
        <div>
            <button type="submit">登録</button>
        </div>
    </form:form>

    <p><a href="${pageContext.request.contextPath}/webauthn/login">既にアカウントをお持ちの方はこちら</a></p>
    <jsp:include page="../layout/footer.jsp" />
</div>
</body>
</html>
