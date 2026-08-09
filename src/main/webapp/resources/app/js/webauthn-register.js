/**
 * WebAuthn credential registration flow.
 * Depends on webauthn-utils.js being loaded first.
 */
'use strict';

var WebAuthnRegister = (function () {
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
     * Convert the server-side PublicKeyCredentialCreationOptions JSON
     * (binary fields as Base64URL strings) to the format expected by
     * navigator.credentials.create() (binary fields as ArrayBuffer).
     *
     * Only the fields specified by the WebAuthn spec are converted:
     *   - publicKey.challenge
     *   - publicKey.user.id
     *   - publicKey.excludeCredentials[].id
     */
    function prepareCreationOptions(pk) {
        var result = JSON.parse(JSON.stringify(pk)); // shallow clone

        console.log('[WebAuthn] converting challenge:', pk.challenge);
        result.challenge = WebAuthnUtils.base64UrlToUint8Array(pk.challenge).buffer;

        console.log('[WebAuthn] converting user.id:', pk.user.id);
        result.user = Object.assign({}, pk.user, {
            id: WebAuthnUtils.base64UrlToUint8Array(pk.user.id).buffer
        });

        if (pk.excludeCredentials && pk.excludeCredentials.length > 0) {
            result.excludeCredentials = pk.excludeCredentials.map(function (cred) {
                return Object.assign({}, cred, {
                    id: WebAuthnUtils.base64UrlToUint8Array(cred.id).buffer
                });
            });
        }

        return result;
    }

    async function doRegister() {
        var btn = document.getElementById('registerBtn');
        if (btn) btn.disabled = true;
        setStatus('認証器を準備中...', false);

        try {
            // Step 1: Get creation options from the server
            var optionsResp = await postJson(config.optionsUrl, '{}');
            if (!optionsResp.ok) {
                var err = await optionsResp.json();
                throw new Error(err.message || 'オプション取得エラー');
            }
            var optionsJson = await optionsResp.json();
            console.log('[WebAuthn] register options response:', JSON.stringify(optionsJson));

            // Step 2: Convert Base64URL fields to ArrayBuffer (only spec-defined binary fields)
            var pk = optionsJson.publicKey;
            if (!pk) {
                throw new Error('サーバーレスポンスに publicKey がありません: ' + JSON.stringify(optionsJson));
            }
            console.log('[WebAuthn] challenge:', pk.challenge);
            console.log('[WebAuthn] user.id:', pk.user && pk.user.id);
            var publicKey = prepareCreationOptions(pk);

            // Step 3: Invoke the browser WebAuthn API
            setStatus('認証器を操作してください...', false);
            var credential = await navigator.credentials.create({ publicKey: publicKey });

            // Step 4: Encode the credential for JSON transport
            var credJson = JSON.stringify(WebAuthnUtils.credentialToJson(credential));

            // Step 5: Send the attestation to the server for verification
            setStatus('認証器を検証中...', false);
            var verifyResp = await postJson(config.verifyUrl, credJson);
            if (!verifyResp.ok) {
                var verifyErr = await verifyResp.json();
                throw new Error(verifyErr.message || '検証エラー');
            }

            setStatus('FIDO2認証器の登録に成功しました！ログイン画面に移動します...', false);
            setTimeout(function () {
                window.location.href = config.redirectUrl;
            }, 2000);

        } catch (e) {
            if (e.name === 'NotAllowedError') {
                setStatus('認証器の操作がキャンセルされました。', true);
            } else {
                setStatus('登録に失敗しました: ' + e.message, true);
            }
            if (btn) btn.disabled = false;
        }
    }

    function init(cfg) {
        config = cfg;
        if (!window.PublicKeyCredential) {
            setStatus('このブラウザはWebAuthnをサポートしていません。', true);
            var btn = document.getElementById('registerBtn');
            if (btn) btn.disabled = true;
            return;
        }
        var btn = document.getElementById('registerBtn');
        if (btn) {
            btn.addEventListener('click', doRegister);
        }
    }

    return { init: init };
})();
