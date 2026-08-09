<!DOCTYPE html>
<html lang="ja">
<head>
    <meta charset="UTF-8" />
    <title>FIDO2認証器の登録</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/app/css/styles.css" />
</head>
<body>
<div class="container">
    <h1>FIDO2認証器の登録</h1>

    <c:if test="${not empty successMessage}">
        <div class="success">${f:h(successMessage)}</div>
    </c:if>
    <c:if test="${not empty errorMessage}">
        <div class="error">${f:h(errorMessage)}</div>
    </c:if>

    <p>ユーザー名: <strong>${f:h(username)}</strong></p>
    <p>「登録」ボタンをクリックすると、Windows Hello / Touch ID などの認証器が起動します。</p>

    <button id="registerBtn" type="button">FIDO2認証器を登録</button>
    <div id="statusMsg"></div>

    <p><a href="${pageContext.request.contextPath}/webauthn/login">ログイン画面へ</a></p>
    <jsp:include page="../layout/footer.jsp" />
</div>
<script src="${pageContext.request.contextPath}/resources/app/js/webauthn-utils.js"></script>
<script src="${pageContext.request.contextPath}/resources/app/js/webauthn-register.js"></script>
<script>
    WebAuthnRegister.init({
        username: '${f:js(username)}',
        optionsUrl: '${pageContext.request.contextPath}/webauthn/register/options',
        verifyUrl:  '${pageContext.request.contextPath}/webauthn/register/verify',
        redirectUrl: '${pageContext.request.contextPath}/webauthn/login',
        csrfHeaderName: '${_csrf.headerName}',
        csrfToken:      '${_csrf.token}'
    });
</script>
</body>
</html>
