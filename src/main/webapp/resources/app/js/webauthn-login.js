/**
 * WebAuthn authentication (login) flow.
 * Depends on webauthn-utils.js being loaded first.
 */
'use strict';

var WebAuthnLogin = (function () {
    var config = {};

    function setStatus(msg, isError) {
        var el = document.getElementById('statusMsg');
        if (el) {
            el.textContent = msg;
            el.style.color = isError ? 'red' : 'green';
        }
    }

    function postJson(url, body) {
        return fetch(url, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                'Accept': 'application/json',
                'X-Requested-With': 'XMLHttpRequest',
                [config.csrfHeaderName]: config.csrfToken
            },
            body: typeof body === 'string' ? body : JSON.stringify(body)
        });
    }

    /**
     * Convert the server-side PublicKeyCredentialRequestOptions JSON
     * (binary fields as Base64URL strings) to the format expected by
     * navigator.credentials.get() (binary fields as ArrayBuffer).
     *
     * Only the fields specified by the WebAuthn spec are converted:
     *   - publicKey.challenge
     *   - publicKey.allowCredentials[].id
     */
    function prepareRequestOptions(pk) {
        var result = JSON.parse(JSON.stringify(pk)); // shallow clone

        result.challenge = WebAuthnUtils.base64UrlToUint8Array(pk.challenge).buffer;

        if (pk.allowCredentials && pk.allowCredentials.length > 0) {
            result.allowCredentials = pk.allowCredentials.map(function (cred) {
                return Object.assign({}, cred, {
                    id: WebAuthnUtils.base64UrlToUint8Array(cred.id).buffer
                });
            });
        }

        return result;
    }

    async function doLogin() {
        var btn = document.getElementById('loginBtn');
        var usernameEl = document.getElementById('username');
        var username = usernameEl ? usernameEl.value.trim() : '';

        if (!username) {
            setStatus('ユーザー名を入力してください。', true);
            return;
        }
        if (btn) btn.disabled = true;
        setStatus('チャレンジを取得中...', false);

        try {
            // Step 1: Get assertion options from the server
            var optionsResp = await postJson(config.optionsUrl,
                JSON.stringify({ username: username }));
            if (!optionsResp.ok) {
                var err = await optionsResp.json();
                throw new Error(err.message || 'オプション取得エラー');
            }
            var optionsJson = await optionsResp.json();
            console.log('[WebAuthn] login options response:', JSON.stringify(optionsJson));

            // Step 2: Convert Base64URL fields to ArrayBuffer (only spec-defined binary fields)
            var pk = optionsJson.publicKey;
            if (!pk) {
                throw new Error('サーバーレスポンスに publicKey がありません: ' + JSON.stringify(optionsJson));
            }
            console.log('[WebAuthn] allowCredentials count:', pk.allowCredentials ? pk.allowCredentials.length : 0);
            console.log('[WebAuthn] rpId:', pk.rpId);
            console.log('[WebAuthn] userVerification:', pk.userVerification);
            var publicKey = prepareRequestOptions(pk);
            console.log('[WebAuthn] prepared allowCredentials:', JSON.stringify(
                publicKey.allowCredentials
                    ? publicKey.allowCredentials.map(function(c){ return {id: c.id ? c.id.byteLength+'bytes' : null, type: c.type, transports: c.transports}; })
                    : []
            ));

            // Step 3: Invoke the browser WebAuthn API
            setStatus('認証器を操作してください...', false);
            var assertion = await navigator.credentials.get({ publicKey: publicKey });

            // Step 4: Encode the assertion for JSON transport
            var assertionJson = JSON.stringify(WebAuthnUtils.credentialToJson(assertion));

            // Step 5: Send the assertion to the server for verification
            setStatus('認証中...', false);
            var verifyResp = await postJson(config.verifyUrl, assertionJson);
            if (!verifyResp.ok) {
                var verifyErr = await verifyResp.json();
                throw new Error(verifyErr.message || '認証エラー');
            }
            var verifyResult = await verifyResp.json();

            setStatus('ログイン成功！リダイレクトします...', false);
            var redirectUrl = verifyResult.redirectUrl || config.homeUrl || '/home';
            // If the redirect URL has no context path, use the configured home URL
            if (redirectUrl === '/home') {
                redirectUrl = config.homeUrl || redirectUrl;
            }
            window.location.href = redirectUrl;

        } catch (e) {
            console.error('[WebAuthn] login error:', e.name, e.message, e);
            if (e.name === 'NotAllowedError') {
                setStatus('認証器の操作がキャンセルされました。', true);
            } else if (e.name === 'SecurityError') {
                setStatus('セキュリティエラー: RP IDが一致しません。', true);
            } else if (e.name === 'InvalidStateError') {
                setStatus('認証器状態エラー: ' + e.message, true);
            } else {
                setStatus('ログインに失敗しました: [' + e.name + '] ' + e.message, true);
            }
            if (btn) btn.disabled = false;
        }
    }

    function init(cfg) {
        config = cfg;
        if (!window.PublicKeyCredential) {
            setStatus('このブラウザはWebAuthnをサポートしていません。', true);
            var btn = document.getElementById('loginBtn');
            if (btn) btn.disabled = true;
            return;
        }
        var btn = document.getElementById('loginBtn');
        if (btn) {
            btn.addEventListener('click', doLogin);
        }
    }

    return { init: init };
})();
