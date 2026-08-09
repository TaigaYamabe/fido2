<!DOCTYPE html>
<html lang="ja">
<head>
    <meta charset="UTF-8" />
    <title>FIDO2ログイン</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/app/css/styles.css" />
</head>
<body>
<div class="container">
    <h1>FIDO2ログイン</h1>

    <c:if test="${not empty successMessage}">
        <div class="success">${f:h(successMessage)}</div>
    </c:if>
    <c:if test="${not empty errorMessage}">
        <div class="error">${f:h(errorMessage)}</div>
    </c:if>

    <div id="loginForm">
        <div>
            <label for="username">ユーザー名</label>
            <input id="username" type="text" name="username" autocomplete="username" />
        </div>
        <div>
            <button id="loginBtn" type="button">FIDO2でログイン</button>
        </div>
        <div id="statusMsg"></div>
    </div>

    <p><a href="${pageContext.request.contextPath}/register">新規ユーザー登録はこちら</a></p>
    <jsp:include page="../layout/footer.jsp" />
</div>
<script src="${pageContext.request.contextPath}/resources/app/js/webauthn-utils.js"></script>
<script src="${pageContext.request.contextPath}/resources/app/js/webauthn-login.js"></script>
<script>
    WebAuthnLogin.init({
        optionsUrl: '${pageContext.request.contextPath}/webauthn/login/options',
        verifyUrl:  '${pageContext.request.contextPath}/webauthn/login/verify',
        homeUrl:    '${pageContext.request.contextPath}/home',
        csrfHeaderName: '${_csrf.headerName}',
        csrfToken:      '${_csrf.token}'
    });
</script>
</body>
</html>
