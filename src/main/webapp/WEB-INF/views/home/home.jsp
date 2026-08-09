<!DOCTYPE html>
<html lang="ja">
<head>
    <meta charset="UTF-8" />
    <title>ホーム</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/app/css/styles.css" />
</head>
<body>
<div class="container">
    <h1>ようこそ、${f:h(username)} さん！</h1>
    <p>FIDO2認証でログインしました。</p>

    <form method="post" action="${pageContext.request.contextPath}/logout">
        <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}" />
        <button type="submit">ログアウト</button>
    </form>

    <jsp:include page="../layout/footer.jsp" />
</div>
</body>
</html>
