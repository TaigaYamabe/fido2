/**
 * WebAuthn utility functions for Base64URL <-> ArrayBuffer conversion.
 *
 * The WebAuthn API works with ArrayBuffer/TypedArray, while JSON transport uses Base64URL strings.
 * These utilities bridge that gap.
 */
'use strict';

var WebAuthnUtils = (function () {

    /**
     * Decodes a Base64URL string to a Uint8Array (and thus usable as ArrayBuffer).
     * Handles padding-free Base64URL encoding as per RFC 4648 §5.
     */
    function base64UrlToUint8Array(base64url) {
        // Replace URL-safe characters and add padding
        var base64 = base64url.replace(/-/g, '+').replace(/_/g, '/');
        var padding = (4 - (base64.length % 4)) % 4;
        base64 += '='.repeat(padding);
        var binaryStr = atob(base64);
        var bytes = new Uint8Array(binaryStr.length);
        for (var i = 0; i < binaryStr.length; i++) {
            bytes[i] = binaryStr.charCodeAt(i);
        }
        return bytes;
    }

    /**
     * Encodes an ArrayBuffer (or TypedArray) to a Base64URL string (no padding).
     */
    function arrayBufferToBase64Url(buffer) {
        var bytes = new Uint8Array(buffer);
        var binary = '';
        for (var i = 0; i < bytes.byteLength; i++) {
            binary += String.fromCharCode(bytes[i]);
        }
        return btoa(binary)
            .replace(/\+/g, '-')
            .replace(/\//g, '_')
            .replace(/=/g, '');
    }

    /**
     * Recursively converts Base64URL strings inside a JS object to ArrayBuffer.
     * Keys listed in `bufferKeys` will be converted; others are left as-is.
     */
    function convertBase64UrlToBuffer(obj, bufferKeys) {
        if (obj === null || typeof obj !== 'object') return obj;
        if (Array.isArray(obj)) {
            return obj.map(function (item) { return convertBase64UrlToBuffer(item, bufferKeys); });
        }
        var result = {};
        Object.keys(obj).forEach(function (key) {
            if (bufferKeys.indexOf(key) !== -1 && typeof obj[key] === 'string') {
                result[key] = base64UrlToUint8Array(obj[key]).buffer;
            } else {
                result[key] = convertBase64UrlToBuffer(obj[key], bufferKeys);
            }
        });
        return result;
    }

    /**
     * Converts a PublicKeyCredential returned by the browser into a JSON-serialisable object
     * with ArrayBuffer fields encoded as Base64URL strings.
     */
    function credentialToJson(credential) {
        var obj = {
            id: credential.id,
            type: credential.type,
            rawId: arrayBufferToBase64Url(credential.rawId),
            response: {}
        };
        var resp = credential.response;

        // Registration response (AuthenticatorAttestationResponse)
        if (resp.attestationObject !== undefined) {
            obj.response.attestationObject = arrayBufferToBase64Url(resp.attestationObject);
            obj.response.clientDataJSON    = arrayBufferToBase64Url(resp.clientDataJSON);
            if (resp.getTransports) {
                obj.response.transports = resp.getTransports();
            }
        }
        // Authentication response (AuthenticatorAssertionResponse)
        if (resp.authenticatorData !== undefined) {
            obj.response.authenticatorData = arrayBufferToBase64Url(resp.authenticatorData);
            obj.response.clientDataJSON    = arrayBufferToBase64Url(resp.clientDataJSON);
            obj.response.signature         = arrayBufferToBase64Url(resp.signature);
            if (resp.userHandle) {
                obj.response.userHandle = arrayBufferToBase64Url(resp.userHandle);
            }
        }

        // clientExtensionResults is a method, not a property; always include (may be empty {})
        try {
            obj.clientExtensionResults = credential.getClientExtensionResults
                ? credential.getClientExtensionResults()
                : {};
        } catch (e) {
            obj.clientExtensionResults = {};
        }
        return obj;
    }

    return {
        base64UrlToUint8Array: base64UrlToUint8Array,
        arrayBufferToBase64Url: arrayBufferToBase64Url,
        convertBase64UrlToBuffer: convertBase64UrlToBuffer,
        credentialToJson: credentialToJson
    };
})();
