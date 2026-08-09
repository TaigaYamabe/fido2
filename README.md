# FIDO2 / WebAuthn 認証サンプル

Java + Spring Framework（Spring Boot なし）で実装した FIDO2 / WebAuthn 認証サンプルアプリケーションです。

---

## システム構成

```
Browser (WebAuthn API)
       │
       ▼  JSON + Base64URL
Spring MVC (DispatcherServlet)
       │
       ▼
Controller (WebAuthnController / UserController)
       │
       ▼
Service (WebAuthnRegistrationService / WebAuthnAuthenticationService)
       │
       ▼
DAO / Repository (UserRepositoryImpl / WebAuthnCredentialRepositoryImpl)
       │  JdbcTemplate
       ▼
PostgreSQL
```

---

## 使用ライブラリ

| ライブラリ | バージョン | 採用理由 |
|---|---|---|
| **com.yubico:webauthn-server-core** | 2.5.4 | Java 実績 No.1 の WebAuthn ライブラリ。Spring Boot 依存なし。Registration・Authentication・Challenge/Origin/RPID/Signature/SignCount 検証をすべてサポート。 |
| **TERASOLUNA GFW** | 5.11.0.RELEASE | 既存フレームワーク |
| **Spring Framework** | 6.1.x (terasoluna-gfw-parent 管理) | 既存フレームワーク |
| **Spring Security** | 6.x | 既存依存。認証後に SecurityContext を設定するために使用 |
| **Apache Commons DBCP2** | BOM 管理 | JDBC 接続プール |
| **PostgreSQL JDBC Driver** | 42.7.9 | DB 接続 |

---

## Javaバージョン

Java 17

## Spring Frameworkバージョン

Spring Framework 6.1.x（TERASOLUNA GFW 5.11.0.RELEASE により管理）

## PostgreSQLバージョン

PostgreSQL 15 以上を推奨

---

## セットアップ

### 1. PostgreSQL 起動・DB作成

```bash
# DB・ユーザー作成例
psql -U postgres -c "CREATE USER fido2user WITH PASSWORD 'fido2pass';"
psql -U postgres -c "CREATE DATABASE fido2 OWNER fido2user;"
```

### 2. DDL 実行

```bash
psql -U fido2user -d fido2 -f db/ddl/001_create_users.sql
psql -U fido2user -d fido2 -f db/ddl/002_create_webauthn_credentials.sql
```

### 3. アプリケーション設定

`src/main/resources/META-INF/spring/database.properties` を環境に合わせて編集：

```properties
datasource.url=jdbc:postgresql://localhost:5432/fido2
datasource.username=fido2user
datasource.password=fido2pass
```

`src/main/resources/META-INF/spring/webauthn.properties` を環境に合わせて編集：

```properties
# RP ID = アプリの有効ドメイン（ポート・プロトコル不要）
webauthn.rpId=localhost
webauthn.rpName=FIDO2 Demo
# Origin = ブラウザから見たアプリの URL（protocol + host + port）
webauthn.origin=http://localhost:8080
```

> ⚠️ **本番環境では必ず HTTPS を使用してください。**  
> FIDO2/WebAuthn 仕様では、`localhost` を除くすべての RP ID に HTTPS が必須です。  
> 本番では `webauthn.origin=https://your-domain.example.com` と設定してください。

### 4. Webアプリケーション起動

```bash
mvn clean package
# 生成された target/fido2.war を Tomcat 10.x に配備
```

または組み込み Tomcat を利用する場合：

```bash
mvn tomcat7:run
```

アクセス URL: `http://localhost:8080/fido2/`

---

## WebAuthn 設定

### 開発環境

```
RP ID  : localhost
RP Name: FIDO2 Demo
Origin : http://localhost:8080
```

### 本番環境

```
RP ID  : your-domain.example.com
RP Name: Your Application Name
Origin : https://your-domain.example.com
```

> RP ID はブラウザが送る `origin` のドメイン部分と一致または祖先ドメインでなければなりません。

---

## 動作確認手順

### 1. アプリケーションを起動

上記「セットアップ」の手順を実施後、`http://localhost:8080/fido2/` にアクセス。

### 2. ユーザー登録

`http://localhost:8080/fido2/register` にアクセスし、ユーザー名・メールアドレスを入力して登録。

### 3. FIDO2 認証器登録

ユーザー登録後に自動遷移する FIDO2 認証器登録ページで「FIDO2 認証器を登録」ボタンをクリック。

- **Windows Hello**: PIN または指紋認証が起動します
- **macOS Touch ID**: Touch ID が起動します
- **セキュリティキー（YubiKey 等）**: 挿入して PIN 入力 → タッチ

### 4. ログアウト

ホーム画面の「ログアウト」ボタンをクリック。

### 5. FIDO2 でログイン

`http://localhost:8080/fido2/webauthn/login` にアクセスし、ユーザー名を入力して「FIDO2 でログイン」ボタンをクリック。

### 6. ログイン後画面を確認

ログイン成功後、ホーム画面 (`/home`) に遷移し「ようこそ、[ユーザー名] さん！」と表示されます。

### 7. ログアウト

ホーム画面の「ログアウト」ボタンをクリック。

---

## API 仕様

### POST /register

ユーザー登録（ユーザー名 + メールアドレス）。HTML フォーム POST。

| 項目 | 内容 |
|------|------|
| Content-Type | application/x-www-form-urlencoded |
| パラメータ | `username`, `email`, `_csrf` |
| 成功 | 302 → `/webauthn/register` |
| 失敗（重複等） | 200 エラーメッセージ表示 |

---

### POST /webauthn/register/options

FIDO2 認証器登録開始。Challenge を生成してセッションに保存し、`PublicKeyCredentialCreationOptions` を返す。

| 項目 | 内容 |
|------|------|
| Request | `{}` (空 JSON) |
| Response 200 | `{ "publicKey": { "challenge": "...", ... } }` |
| Response 400 | `{ "status": "error", "message": "..." }` |

---

### POST /webauthn/register/verify

FIDO2 認証器登録完了。ブラウザの `navigator.credentials.create()` レスポンスを検証してDBに保存。

| 項目 | 内容 |
|------|------|
| Request | `{ "id": "...", "rawId": "...", "type": "public-key", "response": { "attestationObject": "...", "clientDataJSON": "..." } }` |
| Response 200 | `{ "status": "ok" }` |
| Response 400 | `{ "status": "error", "message": "..." }` |
| エラーケース | Challenge なし・不一致、Origin 不一致、RP ID 不一致、Credential 重複、Attestation 検証失敗 |

---

### POST /webauthn/login/options

認証開始。Challenge を生成してセッションに保存し、`PublicKeyCredentialRequestOptions` を返す。

| 項目 | 内容 |
|------|------|
| Request | `{ "username": "alice" }` |
| Response 200 | `{ "publicKey": { "challenge": "...", "allowCredentials": [...] } }` |
| Response 400 | `{ "status": "error", "message": "..." }` |
| エラーケース | username 未指定、ユーザー不存在 |

---

### POST /webauthn/login/verify

認証完了。ブラウザの `navigator.credentials.get()` レスポンスを検証してセッション確立。

| 項目 | 内容 |
|------|------|
| Request | `{ "id": "...", "rawId": "...", "type": "public-key", "response": { "authenticatorData": "...", "clientDataJSON": "...", "signature": "..." } }` |
| Response 200 | `{ "status": "ok", "redirectUrl": "/home" }` |
| Response 401 | `{ "status": "error", "message": "Authentication failed" }` |
| エラーケース | Challenge なし・不一致、Credential 不存在、Signature 検証失敗、Origin 不一致、RP ID 不一致、SignCount 異常 |

---

### POST /logout

Spring Security 標準ログアウト。

| 項目 | 内容 |
|------|------|
| パラメータ | `_csrf` |
| 成功 | 302 → `/webauthn/login?logout` |

---

## DBテーブル確認用 SQL

```sql
-- ユーザー一覧
SELECT id, username, email, created_at FROM users ORDER BY created_at;

-- 登録済み FIDO2 Credential 一覧
SELECT c.id, u.username, c.credential_id, c.sign_count, c.transports, c.created_at
FROM webauthn_credentials c
JOIN users u ON c.user_id = u.id
ORDER BY c.created_at;
```

---

## セキュリティ対策

| 対策 | 実装箇所 |
|------|----------|
| CSRF | Spring Security CsrfFilter（全 POST に自動付与） |
| XSS | JSP で `${f:h(...)}` によるエスケープ |
| SQL Injection | JdbcTemplate PreparedStatement（パラメータバインド） |
| セッション固定攻撃 | Spring Security `session-fixation="newSession"` |
| HttpOnly Cookie | web.xml `<http-only>true</http-only>` |
| WebAuthn Challenge | 使い捨て（1回使用後セッションから削除） |
| 秘密鍵 | サーバーには保存しない（認証器内に保持） |
| Sign Count | 認証ごとに更新（クローン検知） |

> ⚠️ **本番環境での追加対策**
> - HTTPS の強制（`<secure>true</secure>` を web.xml で有効化）
> - `SameSite=Strict` Cookie 設定
> - レートリミット（認証試行回数制限）
> - ログ監視・不正アクセス検知
